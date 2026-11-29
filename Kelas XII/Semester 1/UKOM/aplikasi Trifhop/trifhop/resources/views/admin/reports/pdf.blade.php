<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="utf-8">
    <title>Laporan Trifhop</title>
    @verbatim
    <style>
        @page { margin: 28px 30px 34px; }
        * { box-sizing: border-box; }
        body { font-family: "DejaVu Sans", sans-serif; color: #0f172a; font-size: 10px; margin: 0; }
        table { width: 100%; border-collapse: collapse; }
        .header { margin-bottom: 18px; border-bottom: 2px solid #4338ca; padding-bottom: 12px; }
        .brand-cell { width: 42px; vertical-align: middle; }
        .brand-mark { width: 34px; height: 34px; border-radius: 8px; background: #4338ca; color: #ffffff; font-size: 20px; font-weight: bold; text-align: center; line-height: 34px; }
        .brand-name { font-size: 16px; font-weight: bold; letter-spacing: .2px; }
        .brand-sub { margin-top: 2px; color: #64748b; font-size: 9px; }
        .doc-title { text-align: right; vertical-align: middle; }
        .doc-title h1 { margin: 0; font-size: 17px; color: #1e1b4b; }
        .doc-title p { margin: 4px 0 0; color: #64748b; font-size: 9px; }
        .period { margin: 0 0 14px; padding: 8px 10px; background: #eef2ff; color: #3730a3; font-size: 9px; }
        .period strong { color: #1e1b4b; }
        .section-title { margin: 18px 0 7px; font-size: 11px; font-weight: bold; color: #1e1b4b; }
        .summary td { width: 25%; padding: 0 4px 0 0; vertical-align: top; }
        .summary .box { border: 1px solid #e2e8f0; border-top: 3px solid #4338ca; padding: 9px; }
        .summary .label { color: #64748b; font-size: 8px; }
        .summary .value { margin-top: 4px; font-size: 13px; font-weight: bold; color: #111827; }
        .summary .note { margin-top: 3px; color: #94a3b8; font-size: 8px; }
        .data th { background: #eef2ff; color: #3730a3; font-size: 8px; text-align: left; padding: 6px; border: 1px solid #e2e8f0; text-transform: uppercase; }
        .data td { padding: 6px; border: 1px solid #e2e8f0; vertical-align: top; }
        .data tr:nth-child(even) td { background: #f8fafc; }
        .right { text-align: right; }
        .muted { color: #64748b; }
        .empty { padding: 10px; color: #64748b; text-align: center; }
        .footer { margin-top: 18px; padding-top: 8px; border-top: 1px solid #e2e8f0; color: #94a3b8; font-size: 8px; }
        .footer .right { text-align: right; }
        .avoid-break { page-break-inside: avoid; }
    </style>
    @endverbatim
</head>
<body>
    <table class="header">
        <tr>
            <td class="brand-cell"><div class="brand-mark">T</div></td>
            <td>
                <div class="brand-name">Trifhop</div>
                <div class="brand-sub">Thrift Shop &amp; Consignment</div>
            </td>
            <td class="doc-title">
                <h1>Laporan Penjualan</h1>
                <p>Dokumen internal toko</p>
            </td>
        </tr>
    </table>

    <div class="period">
        Periode: <strong>{{ $startDate->translatedFormat("d F Y") }} &ndash; {{ $endDate->translatedFormat("d F Y") }}</strong>
        &nbsp;&middot;&nbsp; Dibuat: {{ now()->translatedFormat("d M Y H:i") }}
    </div>

    <div class="section-title">Ringkasan</div>
    <table class="summary">
        <tr>
            <td><div class="box"><div class="label">Total pendapatan</div><div class="value">Rp {{ number_format((float) $totalRevenue, 0, ",", ".") }}</div><div class="note">Pesanan selesai</div></div></td>
            <td><div class="box"><div class="label">Total pesanan</div><div class="value">{{ number_format($totalOrders) }}</div><div class="note">Semua transaksi</div></div></td>
            <td><div class="box"><div class="label">Rata-rata pesanan</div><div class="value">Rp {{ number_format((float) $averageOrder, 0, ",", ".") }}</div><div class="note">Per pesanan selesai</div></div></td>
            <td><div class="box"><div class="label">Produk terjual</div><div class="value">{{ number_format($productsSold) }}</div><div class="note">Unit dari pesanan selesai</div></div></td>
        </tr>
    </table>

    <div class="avoid-break">
        <div class="section-title">Penjualan bulanan</div>
        <table class="data">
            <thead><tr><th>Bulan</th><th class="right">Pesanan</th><th class="right">Pendapatan</th></tr></thead>
            <tbody>
            @forelse($salesByMonth as $row)
                <tr><td>{{ $row->label }}</td><td class="right">{{ number_format($row->orders) }}</td><td class="right">Rp {{ number_format((float) $row->total, 0, ",", ".") }}</td></tr>
            @empty
                <tr><td colspan="3" class="empty">Belum ada penjualan pada periode ini.</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>

    <div class="avoid-break">
        <div class="section-title">Penjualan per kategori</div>
        <table class="data">
            <thead><tr><th>Kategori</th><th class="right">Pendapatan</th></tr></thead>
            <tbody>
            @forelse($salesByCategory as $row)
                <tr><td>{{ $row->name }}</td><td class="right">Rp {{ number_format((float) $row->total, 0, ",", ".") }}</td></tr>
            @empty
                <tr><td colspan="2" class="empty">Belum ada penjualan kategori pada periode ini.</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>

    <div class="avoid-break">
        <div class="section-title">Produk terlaris</div>
        <table class="data">
            <thead><tr><th>#</th><th>Produk</th><th>Kategori</th><th class="right">Unit</th><th class="right">Pendapatan</th></tr></thead>
            <tbody>
            @forelse($topProducts as $index => $product)
                <tr><td>{{ $index + 1 }}</td><td>{{ $product->name }}</td><td>{{ $product->category?->name ?? "-" }}</td><td class="right">{{ number_format((float) $product->total_sold) }}</td><td class="right">Rp {{ number_format((float) $product->revenue, 0, ",", ".") }}</td></tr>
            @empty
                <tr><td colspan="5" class="empty">Belum ada produk terjual pada periode ini.</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>

    <table class="footer">
        <tr>
            <td>Trifhop &middot; Laporan dibuat otomatis dari data transaksi.</td>
            <td class="right">Dokumen internal</td>
        </tr>
    </table>
</body>
</html>