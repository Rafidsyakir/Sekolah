<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Product;
use App\Models\Category;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;

class ProductController extends Controller
{
    public function index(Request $request)
    {
        $query = Product::with('category');
        $stockFilter = $request->query('stock', 'all');
        $search = trim((string) $request->query('search', ''));
        $sort = $request->query('sort', 'created_at');
        $direction = $request->query('direction', 'desc');

        if (in_array($stockFilter, ['in_stock', 'low_stock', 'out_of_stock'], true)) {
            match ($stockFilter) {
                'in_stock' => $query->where('stock', '>', 5),
                'low_stock' => $query->whereBetween('stock', [1, 5]),
                'out_of_stock' => $query->where('stock', 0),
            };
        }

        if ($search !== '') {
            $query->where(function ($searchQuery) use ($search): void {
                $searchQuery->where('name', 'like', "%{$search}%")
                    ->orWhere('description', 'like', "%{$search}%")
                    ->orWhere('brand', 'like', "%{$search}%")
                    ->orWhereHas('category', function ($categoryQuery) use ($search): void {
                        $categoryQuery->where('name', 'like', "%{$search}%");
                    });
            });
        }

        $allowedSorts = ['name', 'price', 'stock', 'created_at'];
        $sort = in_array($sort, $allowedSorts, true) ? $sort : 'created_at';
        $direction = $direction === 'asc' ? 'asc' : 'desc';
        $products = $query->orderBy($sort, $direction)->paginate(20)->withQueryString();
        
        // Stats untuk dashboard products
        $totalProducts = Product::count();
        $inStock = Product::where('stock', '>', 0)->count();
        $lowStock = Product::where('stock', '<=', 5)->where('stock', '>', 0)->count();
        $outOfStock = Product::where('stock', 0)->count();
        
        return view('admin.products.index', compact(
            'products',
            'totalProducts',
            'inStock',
            'lowStock',
            'outOfStock',
            'stockFilter',
            'search',
            'sort',
            'direction'
        ));
    }

    public function create()
    {
        $categories = Category::all();
        return view('admin.products.create', compact('categories'));
    }

    public function store(Request $request)
    {
        Log::info('📝 ADMIN PRODUCT CREATE REQUEST', [
            'user_id' => $request->user()?->id,
            'has_file' => $request->hasFile('image'),
            'form_data' => $request->except('image'),
        ]);

        try {
$validated = $request->validate([
                'category_id' => 'required|exists:categories,id',
                'name' => 'required|string|max:255',
                'price' => 'required|numeric|min:0',
                'description' => 'required|string',
                'condition' => 'nullable|string',
                'size' => 'nullable|string',
                'brand' => 'nullable|string|max:100',
                'color' => 'nullable|string|max:50',
                'image' => 'required|image|mimes:jpeg,png,jpg,webp|max:2048',
                'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:2048',
                'stock' => 'required|integer|min:0',
            ]);

            // Set default values for new required fields if not provided
            if (empty($validated['condition'])) {
                $validated['condition'] = 'new';
            }
            if (empty($validated['size'])) {
                $validated['size'] = 'One Size';
            }

            // Handle main image upload
            if ($request->hasFile('image')) {
                $image = $request->file('image');
                $imageName = time() . '_' . $image->getClientOriginalName();

                if (!is_dir(public_path('images/products'))) {
                    mkdir(public_path('images/products'), 0755, true);
                    Log::info('📁 Created images/products directory');
                }

                $image->move(public_path('images/products'), $imageName);
                $validated['image_url'] = '/images/products/' . $imageName;
                Log::info('✅ Image uploaded', ['image_name' => $imageName]);
            }

            // Handle additional images
            $additionalImageUrls = [];
            if ($request->hasFile('additional_images')) {
                foreach ($request->file('additional_images') as $index => $img) {
                    $addImgName = time() . '_' . $index . '_' . $img->getClientOriginalName();
                    $img->move(public_path('images/products'), $addImgName);
                    $additionalImageUrls[] = '/images/products/' . $addImgName;
                    Log::info('✅ Additional image uploaded', ['image_name' => $addImgName]);
                }
            }
            $validated['additional_images'] = $additionalImageUrls;

            $validated['status'] = $validated['stock'] > 0 ? 'available' : 'sold_out';

            $product = Product::create($validated);
            Log::info('✅ Product created successfully', ['product_id' => $product->id, 'name' => $product->name]);

            return redirect()->route('admin.products.index')
                ->with('success', "Produk '{$product->name}' berhasil ditambahkan.");
        } catch (\Illuminate\Validation\ValidationException $e) {
            Log::warning('⚠️  Validation error in product creation', ['errors' => $e->errors()]);
            return redirect()->back()
                ->withErrors($e->errors())
                ->withInput();
        } catch (\Exception $e) {
            Log::error('❌ Error creating product', ['error' => $e->getMessage(), 'file' => $e->getFile()]);
            return redirect()->back()
                ->with('error', 'Gagal menambahkan produk. Silakan coba lagi.')
                ->withInput();
        }
    }

    public function edit($id)
    {
        $product = Product::findOrFail($id);
        $categories = Category::all();
        return view('admin.products.edit', compact('product', 'categories'));
    }

    public function update(Request $request, $id)
    {
        try {
            $product = Product::findOrFail($id);
            Log::info('📝 ADMIN PRODUCT UPDATE REQUEST', ['product_id' => $id, 'user_id' => $request->user()?->id]);

$validated = $request->validate([
                'category_id' => 'required|exists:categories,id',
                'name' => 'required|string|max:255',
                'price' => 'required|numeric|min:0',
                'description' => 'required|string',
                'condition' => 'nullable|string',
                'size' => 'nullable|string',
                'brand' => 'nullable|string|max:100',
                'color' => 'nullable|string|max:50',
                'status' => 'nullable|in:available,sold_out,discontinued',
                'image' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:2048',
                'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:2048',
                'stock' => 'required|integer|min:0',
            ]);

            // Set default values for new required fields if not provided
            if (empty($validated['condition'])) {
                $validated['condition'] = 'new';
            }
            if (empty($validated['size'])) {
                $validated['size'] = 'One Size';
            }

            // Handle main image upload
            if ($request->hasFile('image')) {
                // Delete old image if exists
                if ($product->image_url && file_exists(public_path($product->image_url))) {
                    unlink(public_path($product->image_url));
                    Log::info('🗑️  Delete old image', ['image_url' => $product->image_url]);
                }

                $image = $request->file('image');
                $imageName = time() . '_' . $image->getClientOriginalName();
                $image->move(public_path('images/products'), $imageName);
                $validated['image_url'] = '/images/products/' . $imageName;
                Log::info('✅ New image uploaded', ['image_name' => $imageName]);
            }

            // Handle additional images (append to existing)
            if ($request->hasFile('additional_images')) {
                $existingImages = $product->additional_images ?? [];
                $newImages = [];
                foreach ($request->file('additional_images') as $index => $img) {
                    $addImgName = time() . '_' . $index . '_' . $img->getClientOriginalName();
                    $img->move(public_path('images/products'), $addImgName);
                    $newImages[] = '/images/products/' . $addImgName;
                    Log::info('✅ Additional image uploaded', ['image_name' => $addImgName]);
                }
                $validated['additional_images'] = array_merge($existingImages, $newImages);
            }

            $validated['status'] = $validated['status'] ?? ($validated['stock'] > 0 ? 'available' : 'sold_out');

            $product->update($validated);
            Log::info('✅ Product updated successfully', ['product_id' => $product->id]);

            return redirect()->route('admin.products.index')
                ->with('success', "Produk '{$product->name}' berhasil diperbarui.");
        } catch (\Illuminate\Validation\ValidationException $e) {
            Log::warning('⚠️  Validation error in product update', ['errors' => $e->errors()]);
            return redirect()->back()
                ->withErrors($e->errors())
                ->withInput();
        } catch (\Exception $e) {
            Log::error('❌ Error updating product', ['error' => $e->getMessage(), 'file' => $e->getFile()]);
            return redirect()->back()
                ->with('error', 'Gagal memperbarui produk. Silakan coba lagi.')
                ->withInput();
        }
    }

    public function destroy($id)
    {
        $product = Product::findOrFail($id);

        // Delete image if exists
        if ($product->image_url && file_exists(public_path($product->image_url))) {
            unlink(public_path($product->image_url));
        }

        $product->delete();

        return redirect()->route('admin.products.index')
            ->with('success', 'Produk berhasil dihapus.');
    }
}
