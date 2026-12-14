package com.example.trifhop.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trifhop.data.model.Category
import com.example.trifhop.ui.theme.MutedSlate

/**
 * Panduan isian produk yang mengikuti kategori.
 *
 * Marketplace Trifhop tidak hanya berisi pakaian, jadi label dan saran ukuran
 * dibuat fleksibel: pengguna selalu bisa mengetik ukuran sendiri, dan saran
 * hanya membantu memilih cepat sesuai jenis barang.
 */
data class ProductFormGuide(
    val sizeLabel: String = "Ukuran / Dimensi (opsional)",
    val sizePlaceholder: String = "Contoh: 30 x 40 cm, 128 GB, 1 liter",
    val sizeSuggestions: List<String> = listOf("Kecil", "Sedang", "Besar", "All Size"),
    val sizeHint: String = "Pilih saran atau ketik sendiri. Kosongkan jika barang tidak punya ukuran.",
    val brandLabel: String = "Merek / Model (opsional)",
    val brandPlaceholder: String = "Contoh: Uniqlo, Samsung, atau merek lokal",
    val variantLabel: String = "Varian / pilihan (opsional)",
    val variantPlaceholder: String = "Contoh: M, L, XL / 128 GB, Hitam / 30x40 cm",
    val variantHint: String = "Isi jika barang punya beberapa pilihan. Pisahkan dengan koma."
)

private val clothingSlugs = setOf(
    "hoodie", "knitwear", "jacket", "t-shirt", "jeans", "dress", "skirt", "sweater",
    "pakaian-pria", "pakaian-wanita"
)

fun productFormGuide(category: Category?): ProductFormGuide {
    val slug = category?.slug?.lowercase().orEmpty()
    return when {
        slug in clothingSlugs -> ProductFormGuide(
            sizeLabel = "Ukuran (opsional)",
            sizePlaceholder = "Contoh: M, L, XL, atau All Size",
            sizeSuggestions = listOf("S", "M", "L", "XL", "XXL", "All Size"),
            sizeHint = "Pilih ukuran yang tersedia atau ketik ukuran sendiri.",
            variantPlaceholder = "Contoh: M, L, XL / Hitam, Putih",
            variantHint = "Isi jika ada beberapa ukuran atau warna. Pisahkan dengan koma."
        )
        slug == "pakaian-anak" -> ProductFormGuide(
            sizeLabel = "Ukuran anak (opsional)",
            sizePlaceholder = "Contoh: 2T, 3-4T, 5-6T",
            sizeSuggestions = listOf("1-2T", "3-4T", "5-6T", "7-8T", "All Size"),
            sizeHint = "Pilih ukuran anak atau ketik sendiri sesuai label barang.",
            variantPlaceholder = "Contoh: 2T, 4T / Biru, Merah",
            variantHint = "Isi jika ada beberapa ukuran atau warna. Pisahkan dengan koma."
        )
        slug == "sepatu" -> ProductFormGuide(
            sizeLabel = "Ukuran sepatu (opsional)",
            sizePlaceholder = "Contoh: 39, 42, atau 44",
            sizeSuggestions = listOf("36", "37", "38", "39", "40", "41", "42", "43", "44", "45"),
            sizeHint = "Pilih nomor sepatu atau ketik ukuran sendiri.",
            variantPlaceholder = "Contoh: 39, 40, 42 / Hitam, Putih",
            variantHint = "Isi jika ada beberapa nomor atau warna. Pisahkan dengan koma."
        )
        slug in setOf("tas-dompet", "aksesoris-fashion", "jam-tangan", "perhiasan") -> ProductFormGuide(
            sizeLabel = "Ukuran / Dimensi (opsional)",
            sizePlaceholder = "Contoh: 30 x 20 cm, diameter 4 cm, atau All Size",
            sizeSuggestions = listOf("All Size", "Kecil", "Sedang", "Besar"),
            sizeHint = "Isi dimensi bila ada, atau pilih All Size untuk barang tanpa ukuran.",
            variantPlaceholder = "Contoh: Emas, Silver / 20 cm, 22 cm",
            variantHint = "Isi jika ada pilihan warna atau ukuran. Pisahkan dengan koma."
        )
        slug in setOf("elektronik-gadget", "hp-tablet") -> ProductFormGuide(
            sizeLabel = "Kapasitas / Ukuran layar (opsional)",
            sizePlaceholder = "Contoh: 128 GB, 256 GB, atau 6,5 inci",
            sizeSuggestions = listOf("64 GB", "128 GB", "256 GB", "512 GB", "1 TB"),
            sizeHint = "Pilih kapasitas atau ketik spesifikasi lain yang penting.",
            brandLabel = "Merek / Model (opsional)",
            brandPlaceholder = "Contoh: Samsung, Xiaomi, Apple",
            variantLabel = "Varian / kapasitas (opsional)",
            variantPlaceholder = "Contoh: 128 GB, Hitam / 256 GB, Silver",
            variantHint = "Isi jika ada beberapa pilihan kapasitas atau warna."
        )
        slug == "laptop-komputer" -> ProductFormGuide(
            sizeLabel = "Ukuran layar / Spesifikasi (opsional)",
            sizePlaceholder = "Contoh: 14 inci, 15 inci, atau 16 inci",
            sizeSuggestions = listOf("11 inci", "13 inci", "14 inci", "15 inci", "16 inci"),
            sizeHint = "Pilih ukuran layar atau ketik spesifikasi singkat.",
            brandLabel = "Merek / Model (opsional)",
            brandPlaceholder = "Contoh: ASUS, Lenovo, HP",
            variantLabel = "Varian / RAM (opsional)",
            variantPlaceholder = "Contoh: 8/256 GB, 16/512 GB",
            variantHint = "Isi jika ada beberapa pilihan RAM atau penyimpanan."
        )
        slug == "gaming-konsol" -> ProductFormGuide(
            sizeLabel = "Kapasitas / Edisi (opsional)",
            sizePlaceholder = "Contoh: 512 GB, 1 TB, Digital, atau Disc",
            sizeSuggestions = listOf("Digital", "Disc", "512 GB", "1 TB"),
            sizeHint = "Pilih edisi atau kapasitas, boleh juga ketik sendiri.",
            brandLabel = "Merek / Model (opsional)",
            brandPlaceholder = "Contoh: PlayStation, Xbox, Nintendo",
            variantLabel = "Varian / edisi (opsional)",
            variantPlaceholder = "Contoh: Digital, Disc / 512 GB, 1 TB",
            variantHint = "Isi jika ada beberapa edisi atau kapasitas."
        )
        slug == "kamera-fotografi" -> ProductFormGuide(
            sizeLabel = "Lensa / Tipe (opsional)",
            sizePlaceholder = "Contoh: Body only, Kit 18-55 mm, atau 50 mm",
            sizeSuggestions = listOf("Body Only", "Kit", "50 mm", "24-70 mm"),
            sizeHint = "Pilih tipe lensa atau ketik sendiri.",
            brandLabel = "Merek / Model (opsional)",
            brandPlaceholder = "Contoh: Canon, Nikon, Sony",
            variantLabel = "Varian / paket (opsional)",
            variantPlaceholder = "Contoh: Body only, Kit / Hitam, Silver",
            variantHint = "Isi jika ada beberapa paket atau warna."
        )
        slug == "audio-headphone" -> ProductFormGuide(
            sizeLabel = "Tipe / Ukuran (opsional)",
            sizePlaceholder = "Contoh: TWS, In-ear, Over-ear, atau Speaker",
            sizeSuggestions = listOf("TWS", "In-ear", "Over-ear", "Speaker"),
            sizeHint = "Pilih tipe perangkat atau ketik sendiri.",
            brandLabel = "Merek / Model (opsional)",
            brandPlaceholder = "Contoh: JBL, Sony, Edifier",
            variantLabel = "Varian / warna (opsional)",
            variantPlaceholder = "Contoh: Hitam, Putih / TWS, Headset",
            variantHint = "Isi jika ada beberapa tipe atau warna."
        )
        slug == "buku-alat-tulis" -> ProductFormGuide(
            sizeLabel = "Ukuran buku (opsional)",
            sizePlaceholder = "Contoh: A5, B5, A4, atau Pocket",
            sizeSuggestions = listOf("Pocket", "A5", "B5", "A4"),
            sizeHint = "Pilih ukuran buku atau ketik sendiri.",
            brandLabel = "Penulis / Penerbit (opsional)",
            brandPlaceholder = "Contoh: Tere Liye, Gramedia",
            variantLabel = "Edisi / Bahasa (opsional)",
            variantPlaceholder = "Contoh: Cetakan 2024, Bahasa Indonesia",
            variantHint = "Isi jika ada beberapa edisi atau bahasa."
        )
        slug in setOf("mainan-hobi", "olahraga-outdoor", "perabot-rumah", "peralatan-rumah-tangga", "dekorasi-kerajinan", "kecantikan-perawatan", "kesehatan", "perlengkapan-bayi", "otomotif", "musik-alat-musik", "perlengkapan-dapur", "tanaman-berkebun", "hewan-peliharaan") -> ProductFormGuide(
            sizeLabel = "Ukuran / Dimensi (opsional)",
            sizePlaceholder = "Contoh: 30 x 40 cm, 1 liter, 5 kg, atau All Size",
            sizeSuggestions = listOf("Kecil", "Sedang", "Besar", "All Size"),
            sizeHint = "Pilih perkiraan ukuran atau tulis detail sendiri. Boleh dikosongkan.",
            variantPlaceholder = "Contoh: Kecil, Sedang, Besar / Merah, Biru",
            variantHint = "Isi jika ada beberapa ukuran atau warna. Pisahkan dengan koma."
        )
        else -> ProductFormGuide()
    }
}

@Composable
fun FlexibleSizeField(
    value: String,
    onValueChange: (String) -> Unit,
    guide: ProductFormGuide,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        TrifhopTextField(
            value = value,
            onValueChange = onValueChange,
            label = guide.sizeLabel,
            placeholder = guide.sizePlaceholder,
            supportingText = guide.sizeHint
        )
        if (guide.sizeSuggestions.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            Text("Pilihan cepat", color = MutedSlate, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                guide.sizeSuggestions.forEach { suggestion ->
                    TrifhopPill(
                        text = suggestion,
                        selected = value.trim().equals(suggestion, ignoreCase = true),
                        onClick = { onValueChange(suggestion) }
                    )
                }
            }
        }
    }
}