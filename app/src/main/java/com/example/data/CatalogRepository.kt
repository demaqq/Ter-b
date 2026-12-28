package com.example.data

import com.example.model.GeoCoordinate
import com.example.model.MapLandmark
import com.example.model.MenuItem
import com.example.model.Store
import com.example.model.StoreCategory

object CatalogRepository {

    val addisLandmarks = listOf(
        MapLandmark("lm_meskel", "Meskel Square", "መስቀል አደባባይ", GeoCoordinate(9.0105, 38.7618), "Square", "🏛️"),
        MapLandmark("lm_bole", "Bole Medhanialem", "ቦሌ መድኃኔዓለም", GeoCoordinate(8.9952, 38.7884), "District", "⛪"),
        MapLandmark("lm_kazanchis", "Kazanchis", "ካዛንቺስ", GeoCoordinate(9.0195, 38.7725), "Business Hub", "🏢"),
        MapLandmark("lm_piassa", "Piassa Churchill", "ፒያሳ ቸርችል", GeoCoordinate(9.0350, 38.7520), "Heritage", "🕰️"),
        MapLandmark("lm_mexico", "Mexico Square", "ሜክሲኮ አደባባይ", GeoCoordinate(9.0080, 38.7450), "Square", "🚕"),
        MapLandmark("lm_sarbet", "Sarbet AU", "ሳርቤት አፍሪካ ህብረት", GeoCoordinate(8.9980, 38.7360), "Diplomatic", "🌐"),
        MapLandmark("lm_megenagna", "Megenagna Hub", "መገናኛ", GeoCoordinate(9.0220, 38.8020), "Terminal", "🚏"),
        MapLandmark("lm_cmc", "CMC Michael", "ሲኤምሲ ሚካኤል", GeoCoordinate(9.0250, 38.8450), "Residential", "🏘️"),
        MapLandmark("lm_22", "22 Mazoria", "ሃያ ሁለት ማዞሪያ", GeoCoordinate(9.0145, 38.7870), "Commercial", "🛍️")
    )

    val stores = listOf(
        Store(
            id = "st_kategna",
            name = "Kategna Restaurant",
            amharicName = "ካቴኛ የባህል ምግብ ቤት",
            category = StoreCategory.RESTAURANTS,
            rating = 4.9,
            reviewsCount = 1840,
            deliveryTimeMin = 20,
            deliveryFeeEtb = 45.0,
            address = "Bole Medhanialem Road, Addis Ababa",
            bannerEmoji = "🍲",
            accentColorHex = 0xFFFFB800,
            tags = listOf("Traditional", "Special Kitfo", "Tibs", "Enjera"),
            coordinate = GeoCoordinate(8.9952, 38.7884),
            neighborhood = "Bole Medhanialem",
            menuItems = listOf(
                MenuItem("mi_kategna_1", "st_kategna", "Special Kategna Kitfo", "ካቴኛ ልዩ ክትፎ በቆጮ", "Finely minced lean beef with Ethiopian spiced butter (Niter Kibbeh) and mitmita, served with kocho and ayib.", 480.0, "🥩", "Traditional", isPopular = true),
                MenuItem("mi_kategna_2", "st_kategna", "Shekla Special Tibs", "የሸክላ ልዩ ጥብስ", "Sizzling beef tenderloin sauteed with rosemary, red onions, garlic, and jalapenos on a clay brazier.", 450.0, "🥘", "Traditional", isPopular = true),
                MenuItem("mi_kategna_3", "st_kategna", "Doro Wat Banquet", "የዶሮ ወጥ በአይብ", "Slow-simmered rich berbere chicken stew with hard-boiled eggs and fresh cottage cheese.", 520.0, "🍗", "Traditional", isPopular = true),
                MenuItem("mi_kategna_4", "st_kategna", "Beyaynetu Fasting Platter", "የፆም በያይነቱ", "Combination of spicy lentils, yellow split peas, collard greens, shiro, and beetroot salad on teff injera.", 320.0, "🥗", "Fasting", isVegetarian = true)
            )
        ),
        Store(
            id = "st_sishu",
            name = "Sishu Burger & Fries",
            amharicName = "ሲሹ በርገር",
            category = StoreCategory.RESTAURANTS,
            rating = 4.8,
            reviewsCount = 920,
            deliveryTimeMin = 18,
            deliveryFeeEtb = 35.0,
            address = "Kera / Sarbet, Addis Ababa",
            bannerEmoji = "🍔",
            accentColorHex = 0xFFE5A000,
            tags = listOf("Burgers", "Gourmet", "Fries", "Milkshakes"),
            coordinate = GeoCoordinate(8.9980, 38.7360),
            neighborhood = "Sarbet AU",
            menuItems = listOf(
                MenuItem("mi_sishu_1", "st_sishu", "Double Cheese Terb Burger", "ደብል ቺዝ ተርብ በርገር", "Juicy 100% prime beef double patty, sharp cheddar, secret spicy sauce, caramelized onions on brioche bun.", 380.0, "🍔", "Burgers", isPopular = true),
                MenuItem("mi_sishu_2", "st_sishu", "Crispy Truffle Fries", "የድንች ጥብስ በቺዝ", "Hand-cut golden fries tossed with sea salt, rosemary herbs, and special dipping mayo.", 150.0, "🍟", "Sides"),
                MenuItem("mi_sishu_3", "st_sishu", "Avocado Bacon Deluxe", "አቮካዶ ቤከን በርገር", "Smoked beef bacon, fresh avocado slices, garlic aioli, tomato, and fresh lettuce.", 410.0, "🥑", "Burgers", isPopular = true)
            )
        ),
        Store(
            id = "st_safeway",
            name = "Safeway Supermarket",
            amharicName = "ሴፍዌይ ሱፐርማርኬት",
            category = StoreCategory.GROCERIES,
            rating = 4.7,
            reviewsCount = 2400,
            deliveryTimeMin = 25,
            deliveryFeeEtb = 50.0,
            address = "Kazanchis ECA, Addis Ababa",
            bannerEmoji = "🛒",
            accentColorHex = 0xFF10B981,
            tags = listOf("Groceries", "Fresh Fruits", "Dairy", "Household"),
            coordinate = GeoCoordinate(9.0195, 38.7725),
            neighborhood = "Kazanchis",
            menuItems = listOf(
                MenuItem("mi_safe_1", "st_safeway", "Organic Ethiopian Honey 1kg", "የተፈጥሮ ማር (1 ኪ.ግ)", "100% pure raw amber honey from Tigray and Gojjam highlands.", 650.0, "🍯", "Pantry", isPopular = true),
                MenuItem("mi_safe_2", "st_safeway", "Fresh Highland Milk 1L Pack", "የላም ወተት (1 ሊትር)", "Fresh pasteurized whole cow milk, enriched with calcium and Vitamin D.", 95.0, "🥛", "Dairy"),
                MenuItem("mi_safe_3", "st_safeway", "Avocado & Mango Box (2kg)", "አቮካዶ እና ማንጎ ቅልቅል", "Farm-fresh ripe avocados and juicy Harar mangoes.", 280.0, "🥭", "Fruits", isVegetarian = true),
                MenuItem("mi_safe_4", "st_safeway", "Premium Spiced Berbere 500g", "ልዩ የሽሮ እና በርበሬ ቅመም", "Aromatic homemade berbere spice blend for authentic cooking.", 220.0, "🌶️", "Spices")
            )
        ),
        Store(
            id = "st_tomoca",
            name = "Tomoca Coffee & Mulmul Bakery",
            amharicName = "ቶሞካ ቡና እና ሙልሙል ኬክ",
            category = StoreCategory.BAKERY,
            rating = 4.9,
            reviewsCount = 3100,
            deliveryTimeMin = 15,
            deliveryFeeEtb = 30.0,
            address = "Piassa Churchill Ave, Addis Ababa",
            bannerEmoji = "☕",
            accentColorHex = 0xFF8B5A2B,
            tags = listOf("Original Coffee", "Pastries", "Cakes", "Breakfast"),
            coordinate = GeoCoordinate(9.0350, 38.7520),
            neighborhood = "Piassa",
            menuItems = listOf(
                MenuItem("mi_tom_1", "st_tomoca", "Original Macchiato Double", "ቶሞካ ማኪያቶ ደብል", "Legendary Italian-Ethiopian dark roast espresso crowned with velvety steamed milk foam.", 75.0, "☕", "Coffee", isPopular = true),
                MenuItem("mi_tom_2", "st_tomoca", "Fresh Croissant Butter", "ትኩስ ክሮሳንት", "Flaky, multi-layered French-style butter croissant baked fresh every morning.", 90.0, "🥐", "Bakery"),
                MenuItem("mi_tom_3", "st_tomoca", "Black Forest Cake Slice", "ብላክ ፎረስት ኬክ", "Rich chocolate sponge layered with cherries, whipped cream, and chocolate flakes.", 160.0, "🍰", "Cakes", isPopular = true)
            )
        ),
        Store(
            id = "st_lion",
            name = "Lion Express Pharmacy",
            amharicName = "አንበሳ ፈጣን መድሃኒት ቤት",
            category = StoreCategory.PHARMACY,
            rating = 4.8,
            reviewsCount = 780,
            deliveryTimeMin = 15,
            deliveryFeeEtb = 30.0,
            address = "Mexico Square, Addis Ababa",
            bannerEmoji = "💊",
            accentColorHex = 0xFF0072BC,
            tags = listOf("Medicine", "Baby Care", "First Aid", "Supplements"),
            coordinate = GeoCoordinate(9.0080, 38.7450),
            neighborhood = "Mexico Square",
            menuItems = listOf(
                MenuItem("mi_lion_1", "st_lion", "First Aid Rapid Kit", "የመጀመሪያ እርዳታ እቃዎች", "Bandages, antiseptic wipes, sterile gauze, medical tape, and burn cream.", 320.0, "🩹", "First Aid"),
                MenuItem("mi_lion_2", "st_lion", "Vitamin C + Zinc Effervescent", "ቫይታሚን ሲ እና ዚንክ", "Immune support effervescent tablets with natural orange flavor (20 tablets).", 260.0, "🍊", "Vitamins", isPopular = true),
                MenuItem("mi_lion_3", "st_lion", "Baby Care Sensitive Wipes", "የህጻናት ንፅህና መጠበቂያ", "Hypoallergenic, alcohol-free soothing aloe vera baby wipes (80 pcs).", 195.0, "👶", "Baby Care")
            )
        ),
        Store(
            id = "st_kaldis",
            name = "Kaldi's Coffee & Bistro",
            amharicName = "ካልዲስ ቡና እና ቢስትሮ",
            category = StoreCategory.BAKERY,
            rating = 4.8,
            reviewsCount = 1650,
            deliveryTimeMin = 14,
            deliveryFeeEtb = 35.0,
            address = "22 Mazoria / Bole Atlas, Addis Ababa",
            bannerEmoji = "🥐",
            accentColorHex = 0xFF10B981,
            tags = listOf("Iced Latte", "Sandwiches", "Pastry", "Fast"),
            coordinate = GeoCoordinate(9.0145, 38.7870),
            neighborhood = "22 Mazoria",
            menuItems = listOf(
                MenuItem("mi_kal_1", "st_kaldis", "Iced Caramel Macchiato", "አይስድ ካራሜል ማኪያቶ", "Chilled Ethiopian Arabica espresso with cold milk and golden caramel drizzle.", 135.0, "🧋", "Coffee", isPopular = true),
                MenuItem("mi_kal_2", "st_kaldis", "Club Panini Sandwich", "ክለብ ፓኒኒ ሳንድዊች", "Grilled sourdough panini with roasted chicken, avocado, and herb mayo.", 295.0, "🥪", "Bistro", isPopular = true)
            )
        )
    )

    fun getStoreById(storeId: String): Store? {
        return stores.find { it.id == storeId }
    }
}
