package com.example.cuoiki2.repository

import com.example.cuoiki2.model.Product
import java.util.Locale

data class SampleProductEntry(
    val docId: String,
    val product: Product
)

object SampleProductCatalog {

    val items: List<SampleProductEntry> = listOf(
        // Cà phê (6)
        SampleProductEntry(
            docId = "sample_bac_xiu",
            product = Product(
                name = "Bạc xỉu",
                price = "29.000đ",
                priceL = "35.000đ",
                category = "Cà phê",
                colorHex = "#D7B899",
                imageUrl = "https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?auto=format&fit=crop&w=800&q=80",
                stock = 65
            )
        ),
        SampleProductEntry(
            docId = "sample_ca_phe_sua_da",
            product = Product(
                name = "Cà phê sữa đá",
                price = "25.000đ",
                priceL = "30.000đ",
                category = "Cà phê",
                colorHex = "#8D5524",
                imageUrl = "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=800&q=80",
                stock = 80
            )
        ),
        SampleProductEntry(
            docId = "sample_ca_phe_den_da",
            product = Product(
                name = "Cà phê đen đá",
                price = "22.000đ",
                priceL = "27.000đ",
                category = "Cà phê",
                colorHex = "#3B2314",
                imageUrl = "https://images.unsplash.com/photo-1765690835487-8da60d318d0f?auto=format&fit=crop&w=800&q=80",
                stock = 90
            )
        ),
        SampleProductEntry(
            docId = "sample_ca_phe_latte",
            product = Product(
                name = "Cà phê Latte",
                price = "39.000đ",
                priceL = "45.000đ",
                category = "Cà phê",
                colorHex = "#C69C6D",
                imageUrl = "https://images.unsplash.com/photo-1577968897966-3d4325b36b61?auto=format&fit=crop&w=800&q=80",
                stock = 55
            )
        ),
        SampleProductEntry(
            docId = "sample_cappuccino",
            product = Product(
                name = "Cappuccino",
                price = "42.000đ",
                priceL = "48.000đ",
                category = "Cà phê",
                colorHex = "#A67B5B",
                imageUrl = "https://images.unsplash.com/photo-1572442388796-11668a67e53d?auto=format&fit=crop&w=800&q=80",
                stock = 50
            )
        ),
        SampleProductEntry(
            docId = "sample_ca_phe_muoi",
            product = Product(
                name = "Cà phê muối",
                price = "35.000đ",
                priceL = "42.000đ",
                category = "Cà phê",
                colorHex = "#B88655",
                imageUrl = "https://images.pexels.com/photos/5527551/pexels-photo-5527551.jpeg?auto=compress&cs=tinysrgb&w=800",
                stock = 60
            )
        ),

        // Trà (5)
        SampleProductEntry(
            docId = "sample_tra_dao_cam_sa",
            product = Product(
                name = "Trà đào cam sả",
                price = "35.000đ",
                priceL = "42.000đ",
                category = "Trà",
                colorHex = "#E88A3E",
                imageUrl = "https://images.unsplash.com/photo-1786783506828-d0f8b16e4fbd?auto=format&fit=crop&w=800&q=80",
                stock = 70
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_vai",
            product = Product(
                name = "Trà vải",
                price = "35.000đ",
                priceL = "42.000đ",
                category = "Trà",
                colorHex = "#D97D54",
                imageUrl = "https://images.unsplash.com/photo-1763746648547-418eed449840?auto=format&fit=crop&w=800&q=80",
                stock = 60
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_tac_mat_ong",
            product = Product(
                name = "Trà tắc mật ong",
                price = "25.000đ",
                priceL = "32.000đ",
                category = "Trà",
                colorHex = "#D49B27",
                imageUrl = "https://images.pexels.com/photos/41417478/pexels-photo-41417478/free-photo-of-refreshing-iced-tea-on-table-with-menu.jpeg?auto=compress&cs=tinysrgb&w=800",
                stock = 85
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_chanh",
            product = Product(
                name = "Trà chanh",
                price = "20.000đ",
                priceL = "26.000đ",
                category = "Trà",
                colorHex = "#E2B842",
                imageUrl = "https://images.unsplash.com/photo-1758705206938-a196ac3ae3bb?auto=format&fit=crop&w=800&q=80",
                stock = 95
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_dau_tay",
            product = Product(
                name = "Trà dâu tây",
                price = "36.000đ",
                priceL = "43.000đ",
                category = "Trà",
                colorHex = "#D64550",
                imageUrl = "https://images.unsplash.com/photo-1786783506797-f380febacd19?auto=format&fit=crop&w=800&q=80",
                stock = 55
            )
        ),

        // Trà sữa (5)
        SampleProductEntry(
            docId = "sample_tra_sua_truyen_thong",
            product = Product(
                name = "Trà sữa truyền thống",
                price = "32.000đ",
                priceL = "38.000đ",
                category = "Trà sữa",
                colorHex = "#C89D7C",
                imageUrl = "https://images.pexels.com/photos/11160112/pexels-photo-11160112.jpeg?auto=compress&cs=tinysrgb&w=800",
                stock = 75
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_sua_tran_chau_duong_den",
            product = Product(
                name = "Trà sữa trân châu đường đen",
                price = "38.000đ",
                priceL = "45.000đ",
                category = "Trà sữa",
                colorHex = "#7B4B2A",
                imageUrl = "https://images.unsplash.com/photo-1789439522324-e5520b19d23c?auto=format&fit=crop&w=800&q=80",
                stock = 70
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_sua_matcha",
            product = Product(
                name = "Trà sữa Matcha",
                price = "39.000đ",
                priceL = "46.000đ",
                category = "Trà sữa",
                colorHex = "#6A994E",
                imageUrl = "https://images.unsplash.com/photo-1738670768188-4f8b04fda025?auto=format&fit=crop&w=800&q=80",
                stock = 60
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_sua_khoai_mon",
            product = Product(
                name = "Trà sữa khoai môn",
                price = "36.000đ",
                priceL = "43.000đ",
                category = "Trà sữa",
                colorHex = "#9B72AA",
                imageUrl = "https://images.unsplash.com/photo-1570696516188-ade861b84a49?auto=format&fit=crop&w=800&q=80",
                stock = 50
            )
        ),
        SampleProductEntry(
            docId = "sample_tra_sua_oolong_nuong",
            product = Product(
                name = "Trà sữa Oolong nướng",
                price = "37.000đ",
                priceL = "44.000đ",
                category = "Trà sữa",
                colorHex = "#B07D56",
                imageUrl = "https://images.pexels.com/photos/6412836/pexels-photo-6412836.jpeg?auto=compress&cs=tinysrgb&w=800",
                stock = 65
            )
        ),

        // Sữa chua (3)
        SampleProductEntry(
            docId = "sample_sua_chua_viet_quat",
            product = Product(
                name = "Sữa chua việt quất",
                price = "35.000đ",
                priceL = "42.000đ",
                category = "Sữa chua",
                colorHex = "#6B5B95",
                imageUrl = "https://images.unsplash.com/photo-1504473089979-b1c4993a9653?auto=format&fit=crop&w=800&q=80",
                stock = 45
            )
        ),
        SampleProductEntry(
            docId = "sample_sua_chua_dau_tay",
            product = Product(
                name = "Sữa chua dâu tây",
                price = "35.000đ",
                priceL = "42.000đ",
                category = "Sữa chua",
                colorHex = "#E07A8C",
                imageUrl = "https://images.unsplash.com/photo-1562114509-99b783acc766?auto=format&fit=crop&w=800&q=80",
                stock = 50
            )
        ),
        SampleProductEntry(
            docId = "sample_sua_chua_nep_cam",
            product = Product(
                name = "Sữa chua nếp cẩm",
                price = "32.000đ",
                priceL = "39.000đ",
                category = "Sữa chua",
                colorHex = "#5E3A5E",
                imageUrl = "https://images.unsplash.com/photo-1627308594190-a057cd4bfac8?auto=format&fit=crop&w=800&q=80",
                stock = 55
            )
        ),

        // Nước ép (4)
        SampleProductEntry(
            docId = "sample_nuoc_ep_cam",
            product = Product(
                name = "Nước ép cam",
                price = "32.000đ",
                priceL = "39.000đ",
                category = "Nước ép",
                colorHex = "#F29F05",
                imageUrl = "https://images.unsplash.com/photo-1613478223719-2ab802602423?auto=format&fit=crop&w=800&q=80",
                stock = 60
            )
        ),
        SampleProductEntry(
            docId = "sample_nuoc_ep_oi",
            product = Product(
                name = "Nước ép ổi",
                price = "30.000đ",
                priceL = "37.000đ",
                category = "Nước ép",
                colorHex = "#EC8C9D",
                imageUrl = "https://images.unsplash.com/photo-1616099766833-e25aa0965790?auto=format&fit=crop&w=800&q=80",
                stock = 50
            )
        ),
        SampleProductEntry(
            docId = "sample_nuoc_ep_dua_hau",
            product = Product(
                name = "Nước ép dưa hấu",
                price = "29.000đ",
                priceL = "36.000đ",
                category = "Nước ép",
                colorHex = "#E64855",
                imageUrl = "https://images.unsplash.com/photo-1683166263544-e754e85c3e7c?auto=format&fit=crop&w=800&q=80",
                stock = 65
            )
        ),
        SampleProductEntry(
            docId = "sample_nuoc_ep_thom",
            product = Product(
                name = "Nước ép thơm",
                price = "30.000đ",
                priceL = "37.000đ",
                category = "Nước ép",
                colorHex = "#F4C430",
                imageUrl = "https://images.unsplash.com/photo-1523371054106-bbf80586c38c?auto=format&fit=crop&w=800&q=80",
                stock = 55
            )
        ),

        // Sinh tố (3)
        SampleProductEntry(
            docId = "sample_sinh_to_bo",
            product = Product(
                name = "Sinh tố bơ",
                price = "39.000đ",
                priceL = "47.000đ",
                category = "Sinh tố",
                colorHex = "#7CB342",
                imageUrl = "https://images.unsplash.com/photo-1557753478-d111aef068be?auto=format&fit=crop&w=800&q=80",
                stock = 40
            )
        ),
        SampleProductEntry(
            docId = "sample_sinh_to_xoai",
            product = Product(
                name = "Sinh tố xoài",
                price = "36.000đ",
                priceL = "44.000đ",
                category = "Sinh tố",
                colorHex = "#F9B233",
                imageUrl = "https://images.unsplash.com/photo-1619898804188-e7bad4bd2127?auto=format&fit=crop&w=800&q=80",
                stock = 45
            )
        ),
        SampleProductEntry(
            docId = "sample_sinh_to_dau_tay",
            product = Product(
                name = "Sinh tố dâu tây",
                price = "38.000đ",
                priceL = "46.000đ",
                category = "Sinh tố",
                colorHex = "#E85D75",
                imageUrl = "https://images.unsplash.com/photo-1505252585461-04db1eb84625?auto=format&fit=crop&w=800&q=80",
                stock = 45
            )
        ),

        // Soda (3)
        SampleProductEntry(
            docId = "sample_soda_chanh",
            product = Product(
                name = "Soda chanh",
                price = "28.000đ",
                priceL = "34.000đ",
                category = "Soda",
                colorHex = "#8BC34A",
                imageUrl = "https://images.unsplash.com/photo-1551538827-9c037cb4f32a?auto=format&fit=crop&w=800&q=80",
                stock = 70
            )
        ),
        SampleProductEntry(
            docId = "sample_soda_viet_quat",
            product = Product(
                name = "Soda việt quất",
                price = "32.000đ",
                priceL = "39.000đ",
                category = "Soda",
                colorHex = "#3B82C4",
                imageUrl = "https://images.unsplash.com/photo-1794248867189-717e2408a059?auto=format&fit=crop&w=800&q=80",
                stock = 55
            )
        ),
        SampleProductEntry(
            docId = "sample_soda_dau",
            product = Product(
                name = "Soda dâu",
                price = "32.000đ",
                priceL = "39.000đ",
                category = "Soda",
                colorHex = "#E84A5F",
                imageUrl = "https://images.unsplash.com/photo-1626810350897-e9015c7b9e24?auto=format&fit=crop&w=800&q=80",
                stock = 60
            )
        ),

        // Đá xay (3)
        SampleProductEntry(
            docId = "sample_matcha_da_xay",
            product = Product(
                name = "Matcha đá xay",
                price = "46.000đ",
                priceL = "54.000đ",
                category = "Đá xay",
                colorHex = "#558B2F",
                imageUrl = "https://images.unsplash.com/photo-1791216684816-34195d6354de?auto=format&fit=crop&w=800&q=80",
                stock = 40
            )
        ),
        SampleProductEntry(
            docId = "sample_chocolate_da_xay",
            product = Product(
                name = "Chocolate đá xay",
                price = "45.000đ",
                priceL = "53.000đ",
                category = "Đá xay",
                colorHex = "#5D3A1A",
                imageUrl = "https://images.unsplash.com/photo-1577805947697-89e18249d767?auto=format&fit=crop&w=800&q=80",
                stock = 45
            )
        ),
        SampleProductEntry(
            docId = "sample_cookies_cream_da_xay",
            product = Product(
                name = "Cookies & Cream đá xay",
                price = "48.000đ",
                priceL = "55.000đ",
                category = "Đá xay",
                colorHex = "#4E3B31",
                imageUrl = "https://images.unsplash.com/photo-1572490122747-3968b75cc699?auto=format&fit=crop&w=800&q=80",
                stock = 35
            )
        )
    )

    fun normalizeProductName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

    fun filterMissingProducts(
        existingDocIds: Set<String>,
        existingNames: Set<String>,
        catalog: List<SampleProductEntry> = items
    ): List<SampleProductEntry> {
        val seenIds = existingDocIds.toMutableSet()
        val seenNames = existingNames.map(::normalizeProductName).toMutableSet()
        val result = mutableListOf<SampleProductEntry>()
        for (entry in catalog) {
            val normalizedName = normalizeProductName(entry.product.name)
            if (entry.docId in seenIds || normalizedName in seenNames) {
                continue
            }
            seenIds.add(entry.docId)
            seenNames.add(normalizedName)
            result.add(entry)
        }
        return result
    }
}
