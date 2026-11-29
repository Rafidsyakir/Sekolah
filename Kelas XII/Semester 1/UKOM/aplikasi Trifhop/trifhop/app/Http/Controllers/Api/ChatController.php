<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Conversation;
use App\Models\Message;
use App\Models\Offer;
use App\Support\Notifier;
use Illuminate\Http\Request;
use Illuminate\Support\Str;

class ChatController extends Controller
{
    public function index(Request $request)
    {
        $userId = (int) $request->user()->id;

        $conversations = Conversation::with(['buyer', 'seller', 'product'])
            ->where(function ($query) use ($userId) {
                $query->where('buyer_id', $userId)->orWhere('seller_id', $userId);
            })
            ->orderByDesc('last_message_at')
            ->orderByDesc('id')
            ->limit(50)
            ->get();

        $data = $conversations->map(fn (Conversation $conversation) => $this->formatConversation($conversation, $userId));

        return response()->json([
            'success' => true,
            'data' => $data,
            'unread_total' => Message::whereHas('conversation', function ($query) use ($userId) {
                $query->where('buyer_id', $userId)->orWhere('seller_id', $userId);
            })->where('sender_id', '!=', $userId)->whereNull('read_at')->count(),
        ]);
    }

    public function store(Request $request)
    {
        $validated = $request->validate([
            'seller_id' => 'required|integer|exists:users,id',
            'product_id' => 'nullable|integer|exists:products,id',
        ]);

        $buyerId = (int) $request->user()->id;
        $sellerId = (int) $validated['seller_id'];

        if ($buyerId === $sellerId) {
            return response()->json(['success' => false, 'message' => 'Tidak bisa chat dengan diri sendiri'], 422);
        }

        $query = Conversation::where('buyer_id', $buyerId)->where('seller_id', $sellerId);
        if (!empty($validated['product_id'])) {
            $query->where('product_id', $validated['product_id']);
        } else {
            $query->whereNull('product_id');
        }

        $conversation = $query->first();
        if (!$conversation) {
            $conversation = Conversation::create([
                'buyer_id' => $buyerId,
                'seller_id' => $sellerId,
                'product_id' => $validated['product_id'] ?? null,
                'last_message_at' => now(),
            ]);
        }

        $conversation->load(['buyer', 'seller', 'product']);

        return response()->json([
            'success' => true,
            'message' => 'Percakapan siap',
            'data' => $this->formatConversation($conversation, $buyerId) + ['messages' => []],
        ], 201);
    }

    public function show(Request $request, int $id)
    {
        $userId = (int) $request->user()->id;
        $conversation = Conversation::with(['buyer', 'seller', 'product'])->find($id);

        if (!$conversation || !$this->isParticipant($conversation, $userId)) {
            return response()->json(['success' => false, 'message' => 'Percakapan tidak ditemukan'], 404);
        }

        Message::where('conversation_id', $conversation->id)
            ->where('sender_id', '!=', $userId)
            ->whereNull('read_at')
            ->update(['read_at' => now()]);

        $messages = Message::with('offer')
            ->where('conversation_id', $conversation->id)
            ->orderBy('id')
            ->limit(200)
            ->get()
            ->map(fn (Message $message) => $this->formatMessage($message));

        return response()->json([
            'success' => true,
            'data' => $this->formatConversation($conversation, $userId) + ['messages' => $messages],
        ]);
    }

    public function send(Request $request, int $id)
    {
        $validated = $request->validate([
            'body' => 'nullable|string|max:2000',
            'type' => 'nullable|in:text,offer',
            'amount' => 'nullable|integer|min:1000',
        ]);

        $userId = (int) $request->user()->id;
        $conversation = Conversation::with(['buyer', 'seller', 'product'])->find($id);

        if (!$conversation || !$this->isParticipant($conversation, $userId)) {
            return response()->json(['success' => false, 'message' => 'Percakapan tidak ditemukan'], 404);
        }

        $type = $validated['type'] ?? 'text';
        $offer = null;

        if ($type === 'offer') {
            if (!$conversation->product || (int) $conversation->buyer_id !== $userId) {
                return response()->json([
                    'success' => false,
                    'message' => 'Penawaran hanya bisa diajukan pembeli pada produk yang sedang dibahas.',
                ], 422);
            }

            $amount = (int) ($validated['amount'] ?? 0);
            if ($amount < 1000) {
                return response()->json(['success' => false, 'message' => 'Penawaran minimal Rp 1.000.'], 422);
            }
            if ($amount >= (int) $conversation->product->price) {
                return response()->json(['success' => false, 'message' => 'Penawaran harus di bawah harga produk.'], 422);
            }

            $offer = Offer::create([
                'conversation_id' => $conversation->id,
                'product_id' => $conversation->product_id,
                'buyer_id' => $conversation->buyer_id,
                'seller_id' => $conversation->seller_id,
                'amount' => $amount,
                'status' => 'pending',
            ]);
            $body = 'Menawar Rp ' . number_format($amount, 0, ',', '.');
        } else {
            $body = trim((string) ($validated['body'] ?? ''));
            if ($body === '') {
                return response()->json(['success' => false, 'message' => 'Pesan tidak boleh kosong.'], 422);
            }
        }

        $message = Message::create([
            'conversation_id' => $conversation->id,
            'sender_id' => $userId,
            'body' => $body,
            'type' => $type,
            'offer_id' => $offer?->id,
        ]);

        $conversation->update(['last_message_at' => now()]);

        $recipientId = (int) ($conversation->buyer_id === $userId ? $conversation->seller_id : $conversation->buyer_id);
        Notifier::send(
            $recipientId,
            $type === 'offer' ? 'offer' : 'chat',
            $type === 'offer' ? 'Penawaran baru dari ' . $request->user()->name : 'Pesan baru dari ' . $request->user()->name,
            Str::limit($body, 80),
            ['conversation_id' => $conversation->id] + ($offer ? ['offer_id' => $offer->id] : [])
        );

        return response()->json([
            'success' => true,
            'message' => 'Pesan terkirim',
            'data' => $this->formatMessage($message, $offer),
        ], 201);
    }

    public function respondOffer(Request $request, int $offerId)
    {
        $validated = $request->validate(['status' => 'required|in:accepted,rejected']);

        $userId = (int) $request->user()->id;
        $offer = Offer::with(['conversation', 'product'])->find($offerId);

        if (!$offer) {
            return response()->json(['success' => false, 'message' => 'Penawaran tidak ditemukan'], 404);
        }
        if ((int) $offer->seller_id !== $userId) {
            return response()->json(['success' => false, 'message' => 'Hanya penjual yang bisa menjawab penawaran ini.'], 403);
        }
        if ($offer->status !== 'pending') {
            return response()->json(['success' => false, 'message' => 'Penawaran ini sudah diproses.'], 422);
        }

        $accepted = $validated['status'] === 'accepted';
        $offer->update(['status' => $accepted ? 'accepted' : 'rejected']);

        if ($accepted) {
            Offer::where('buyer_id', $offer->buyer_id)
                ->where('product_id', $offer->product_id)
                ->where('id', '!=', $offer->id)
                ->where('status', 'pending')
                ->update(['status' => 'rejected']);
        }

        $formatted = number_format((int) $offer->amount, 0, ',', '.');
        $body = $accepted
            ? 'Penawaran Rp ' . $formatted . ' diterima. Harga nego otomatis dipakai saat checkout.'
            : 'Penawaran Rp ' . $formatted . ' ditolak.';

        $message = Message::create([
            'conversation_id' => $offer->conversation_id,
            'sender_id' => $userId,
            'body' => $body,
            'type' => 'offer',
            'offer_id' => $offer->id,
        ]);

        $offer->conversation?->update(['last_message_at' => now()]);

        Notifier::send(
            (int) $offer->buyer_id,
            'offer',
            $accepted ? 'Penawaran diterima' : 'Penawaran ditolak',
            $body,
            ['conversation_id' => $offer->conversation_id, 'offer_id' => $offer->id]
        );

        return response()->json([
            'success' => true,
            'message' => $accepted ? 'Penawaran diterima' : 'Penawaran ditolak',
            'data' => $this->formatMessage($message, $offer),
        ]);
    }

    public function mine(Request $request)
    {
        $offers = Offer::where('buyer_id', (int) $request->user()->id)
            ->where('status', 'accepted')
            ->latest('id')
            ->get()
            ->map(fn (Offer $offer) => [
                'id' => $offer->id,
                'product_id' => (int) $offer->product_id,
                'seller_id' => (int) $offer->seller_id,
                'amount' => (int) $offer->amount,
                'status' => $offer->status,
            ]);

        return response()->json(['success' => true, 'data' => $offers]);
    }

    public function unreadCount(Request $request)
    {
        $userId = (int) $request->user()->id;

        $count = Message::whereHas('conversation', function ($query) use ($userId) {
            $query->where('buyer_id', $userId)->orWhere('seller_id', $userId);
        })->where('sender_id', '!=', $userId)->whereNull('read_at')->count();

        return response()->json(['success' => true, 'data' => ['unread_count' => $count]]);
    }

    private function formatMessage(Message $message, ?Offer $offer = null): array
    {
        $offer = $offer ?: $message->offer;

        return [
            'id' => $message->id,
            'sender_id' => (int) $message->sender_id,
            'body' => $message->body,
            'type' => $message->type ?: 'text',
            'offer' => $offer ? [
                'id' => $offer->id,
                'amount' => (int) $offer->amount,
                'status' => $offer->status,
                'product_id' => (int) $offer->product_id,
            ] : null,
            'read_at' => $message->read_at,
            'created_at' => $message->created_at,
        ];
    }

    private function isParticipant(Conversation $conversation, int $userId): bool
    {
        return (int) $conversation->buyer_id === $userId || (int) $conversation->seller_id === $userId;
    }

    private function formatConversation(Conversation $conversation, int $userId): array
    {
        $other = (int) $conversation->buyer_id === $userId ? $conversation->seller : $conversation->buyer;
        $lastMessage = Message::where('conversation_id', $conversation->id)->latest('id')->first();
        $unread = Message::where('conversation_id', $conversation->id)
            ->where('sender_id', '!=', $userId)
            ->whereNull('read_at')
            ->count();

        return [
            'id' => $conversation->id,
            'buyer_id' => (int) $conversation->buyer_id,
            'seller_id' => (int) $conversation->seller_id,
            'other_user' => $other ? [
                'id' => $other->id,
                'name' => $other->name,
                'role' => $other->role,
            ] : null,
            'product' => $conversation->product ? [
                'id' => $conversation->product->id,
                'name' => $conversation->product->name,
                'image_url' => $conversation->product->image_url,
                'price' => (float) $conversation->product->price,
            ] : null,
            'last_message' => $lastMessage?->body,
            'last_message_at' => $lastMessage?->created_at,
            'unread_count' => $unread,
        ];
    }
}