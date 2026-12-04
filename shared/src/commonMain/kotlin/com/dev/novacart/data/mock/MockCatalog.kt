package com.dev.novacart.data.mock

import com.dev.novacart.domain.model.Banner
import com.dev.novacart.domain.model.BannerTarget
import com.dev.novacart.domain.model.AppNotification
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.ProductVariant

/** Builds an Unsplash CDN URL for a photo id at a phone-friendly size. */
private fun photo(id: String): String =
    "https://images.unsplash.com/photo-$id?auto=format&fit=crop&w=1400&q=80"

/** Seed reviews for a product, varied so the reviews panel looks realistic. */
private fun reviews(productId: String, name: String): List<ProductReview> = listOf(
    ProductReview("Meera", 5, "Exactly as pictured", "$name has a considered fit and has stayed in my weekly rotation.", id = "${productId}_r1", productId = productId, createdAt = 1_762_400_000_000),
    ProductReview("Arun", 4, "Quietly well made", "True to the description. The fabric feels better in person than online.", id = "${productId}_r2", productId = productId, createdAt = 1_761_900_000_000),
    ProductReview("Sana", 5, "Worth the wait", "Arrived well packed and a day early. I’ve already recommended it to two friends.", id = "${productId}_r3", productId = productId, createdAt = 1_761_200_000_000),
    ProductReview("Karthik", 3, "Good, runs slightly large", "Nice finish, but I’d size down. Customer support helped me with the exchange.", id = "${productId}_r4", productId = productId, createdAt = 1_760_500_000_000),
)

/** Builds a variant with a derived id and SKU. */
private fun variant(
    productId: String,
    color: String,
    hex: Long,
    size: String,
    stock: Int,
    delta: Long = 0,
) = ProductVariant(
    id = "${productId}_${color.lowercase().replace(' ', '_')}_$size",
    color = color,
    colorHex = hex,
    size = size,
    sku = "${productId.take(4).uppercase()}-${color.take(2).uppercase()}-$size",
    stock = stock,
    priceDelta = delta,
)

/** Standard clothing size run in three colours. */
private fun clothingVariants(id: String): List<ProductVariant> = listOf(
    variant(id, "Ink", 0xFF1C1A17, "S", 4),
    variant(id, "Ink", 0xFF1C1A17, "M", 6),
    variant(id, "Ink", 0xFF1C1A17, "L", 3),
    variant(id, "Ink", 0xFF1C1A17, "XL", 0),
    variant(id, "Sand", 0xFFD9C7A8, "S", 2),
    variant(id, "Sand", 0xFFD9C7A8, "M", 5),
    variant(id, "Sand", 0xFFD9C7A8, "L", 4),
    variant(id, "Sand", 0xFFD9C7A8, "XL", 2),
    variant(id, "Olive", 0xFF5E6748, "M", 3),
    variant(id, "Olive", 0xFF5E6748, "L", 2),
)

/**
 * In-memory demo catalog. It stands in for a real commerce API behind
 * [com.dev.novacart.domain.repository.CatalogRemoteDataSource].
 */
object MockCatalog {
    val categories: List<Category> = listOf(
        Category("clothing", "Clothing", "Shirts, layers, and tailored everyday pieces.", photo("1521572163474-6864f9cf17ab")),
        Category("footwear", "Footwear", "Runners, loafers, and shoes with a quiet profile.", photo("1549298916-b41d501d3772")),
        Category("accessories", "Accessories", "Bags, watches, and small things you reach for daily.", photo("1590874103328-eac38a683ce7")),
        Category("lifestyle", "Lifestyle", "Objects for the desk, the table, and the weekend.", photo("1602143407151-7111542de6e8")),
    )

    val products: List<Product> = listOf(
        product(
            id = "overshirt",
            name = "Everyday Overshirt",
            brand = "Atelier North",
            categoryId = "clothing",
            price = 429_000,
            compareAt = 559_000,
            description = "A relaxed, structured layer in a washed cotton blend. Cut with room through the shoulder and a clean hem that sits well over a tee or on its own.",
            details = listOf("Washed cotton blend", "Mother-of-pearl buttons", "Made in Portugal"),
            images = listOf(photo("1591047139829-d91aecb6caea"), photo("1521572163474-6864f9cf17ab")),
            variants = clothingVariants("overshirt"),
            rating = 4.8,
            reviewsCount = 128,
            tags = listOf("layer", "cotton", "new"),
            isNew = true,
            rank = 1,
            created = 1_762_000_000_000,
        ),
        product(
            id = "linen-shirt",
            name = "Linen Column Shirt",
            brand = "Atelier North",
            categoryId = "clothing",
            price = 379_000,
            compareAt = null,
            description = "Breathable linen with a longer line and a soft collar. It wrinkles the way good linen should, then settles after an hour of wear.",
            details = listOf("100% European linen", "Relaxed column fit", "Garment washed"),
            images = listOf(photo("1603252109303-2751441dd157"), photo("1596755094514-f87e34085b2c")),
            variants = clothingVariants("linen-shirt"),
            rating = 4.6,
            reviewsCount = 86,
            tags = listOf("linen", "shirt", "summer"),
            isNew = true,
            rank = 2,
            created = 1_761_500_000_000,
        ),
        product(
            id = "wool-trouser",
            name = "Tailored Wool Trouser",
            brand = "Field & Form",
            categoryId = "clothing",
            price = 649_000,
            compareAt = 720_000,
            description = "A straight trouser in a mid-weight wool with a pressed crease and a comfortable mid rise. Dresses up a knit or down a tee.",
            details = listOf("Wool with a touch of elastane", "Side pockets and coin pocket", "Unlined for milder weather"),
            images = listOf(photo("1473966968600-fa801b869a1a"), photo("1624378439575-d8705ad7ae80")),
            variants = listOf("Ink", "Stone").flatMap { color ->
                val hex = if (color == "Ink") 0xFF1C1A17 else 0xFFCDBFA8
                listOf("30", "32", "34", "36").mapIndexed { index, size ->
                    variant("wool-trouser", color, hex, size, stock = 4 - index)
                }
            },
            rating = 4.7,
            reviewsCount = 64,
            tags = listOf("tailored", "wool", "trouser"),
            isNew = false,
            rank = 4,
            created = 1_758_000_000_000,
        ),
        product(
            id = "cotton-tee",
            name = "Heavy Cotton Tee",
            brand = "Field & Form",
            categoryId = "clothing",
            price = 189_000,
            compareAt = 229_000,
            description = "A dense jersey tee with a set-in sleeve and a collar that keeps its shape. The kind of basic that makes the rest of the outfit quieter.",
            details = listOf("240 gsm cotton jersey", "Pre-shrunk", "Rib collar"),
            images = listOf(photo("1521572163474-6864f9cf17ab"), photo("1583743814966-8936f5b7be1a")),
            variants = clothingVariants("cotton-tee"),
            rating = 4.5,
            reviewsCount = 240,
            tags = listOf("tee", "cotton", "essential"),
            isNew = false,
            rank = 3,
            created = 1_755_000_000_000,
        ),
        product(
            id = "slip-dress",
            name = "Evening Slip Dress",
            brand = "Atelier North",
            categoryId = "clothing",
            price = 890_000,
            compareAt = null,
            description = "A fluid slip with a slight sheen and a bias cut that moves. Designed to be worn with a flat sandal by day and a small heel after dark.",
            details = listOf("Satin-back crepe", "Bias cut", "Adjustable straps"),
            images = listOf(photo("1496747611176-843222e1e57c"), photo("1515372039744-b8f02a3ae446")),
            variants = listOf(
                variant("slip-dress", "Ivory", 0xFFF3EDE4, "XS", 2),
                variant("slip-dress", "Ivory", 0xFFF3EDE4, "S", 3),
                variant("slip-dress", "Ivory", 0xFFF3EDE4, "M", 2),
                variant("slip-dress", "Black", 0xFF161616, "S", 4),
                variant("slip-dress", "Black", 0xFF161616, "M", 3),
                variant("slip-dress", "Black", 0xFF161616, "L", 1),
            ),
            rating = 4.9,
            reviewsCount = 51,
            tags = listOf("dress", "evening", "gift"),
            isNew = true,
            rank = 5,
            created = 1_762_200_000_000,
        ),
        product(
            id = "studio-runner",
            name = "Studio Runner",
            brand = "Kinetic",
            categoryId = "footwear",
            price = 689_000,
            compareAt = 789_000,
            description = "A lightweight runner with a sculpted sole and a low profile. Cushioned enough for a long day, quiet enough for the office.",
            details = listOf("Leather and mesh upper", "Cushioned midsole", "Rubber outsole"),
            images = listOf(photo("1549298916-b41d501d3772"), photo("1460353581641-37baddab0fa2")),
            variants = shoeVariants("studio-runner", "Chalk" to 0xFFE7E1D8, "Coral" to 0xFFC45C4A),
            rating = 4.6,
            reviewsCount = 173,
            tags = listOf("runner", "sneaker", "comfort"),
            isNew = true,
            rank = 6,
            created = 1_761_800_000_000,
        ),
        product(
            id = "court-sneaker",
            name = "Court Sneaker",
            brand = "Kinetic",
            categoryId = "footwear",
            price = 549_000,
            compareAt = 629_000,
            description = "A clean court shoe in smooth leather with a cupsole. Minimal branding, maximum wear.",
            details = listOf("Full-grain leather", "Cushioned insole", "Stitched toe"),
            images = listOf(photo("1595950653106-6c9ebd614d3a"), photo("1600185365483-26d7a4cc7519")),
            variants = shoeVariants("court-sneaker", "White" to 0xFFF7F7F5, "Ink" to 0xFF1C1A17),
            rating = 4.4,
            reviewsCount = 98,
            tags = listOf("sneaker", "leather", "court"),
            isNew = false,
            rank = 8,
            created = 1_756_000_000_000,
        ),
        product(
            id = "leather-loafer",
            name = "Leather Loafer",
            brand = "Kinetic",
            categoryId = "footwear",
            price = 790_000,
            compareAt = null,
            description = "A soft unlined loafer with a slight almond toe. It collapses a little at the heel the way a good loafer should.",
            details = listOf("Calf leather", "Leather sole", "Unlined"),
            images = listOf(photo("1533867617858-e7b97e060509"), photo("1614252369475-531eba835eb1")),
            variants = shoeVariants("leather-loafer", "Tan" to 0xFFC49A6C, "Black" to 0xFF161616),
            rating = 4.7,
            reviewsCount = 44,
            tags = listOf("loafer", "leather", "formal"),
            isNew = false,
            rank = 9,
            created = 1_754_000_000_000,
        ),
        product(
            id = "city-tote",
            name = "City Tote",
            brand = "Harbour",
            categoryId = "accessories",
            price = 249_000,
            compareAt = 299_000,
            description = "A structured canvas tote with a leather base and an interior pocket that actually fits a laptop sleeve.",
            details = listOf("Waxed canvas", "Leather base", "Fits a 14-inch laptop"),
            images = listOf(photo("1590874103328-eac38a683ce7"), photo("1584917865442-de89df76afd3")),
            variants = listOf(
                variant("city-tote", "Natural", 0xFFD7CBBA, "One", 8),
                variant("city-tote", "Black", 0xFF161616, "One", 5),
            ),
            rating = 4.8,
            reviewsCount = 210,
            tags = listOf("bag", "tote", "work"),
            isNew = false,
            rank = 7,
            created = 1_759_000_000_000,
        ),
        product(
            id = "shoulder-bag",
            name = "Mini Shoulder Bag",
            brand = "Harbour",
            categoryId = "accessories",
            price = 459_000,
            compareAt = null,
            description = "A compact leather bag with a slender strap and a magnetic close. Enough room for a phone, keys, and a small notebook.",
            details = listOf("Vegetable-tanned leather", "Magnetic closure", "Adjustable strap"),
            images = listOf(photo("1566150905458-1bf1fc113f0d"), photo("1548036328-c9fa89d128fa")),
            variants = listOf(
                variant("shoulder-bag", "Cognac", 0xFF8C4A2F, "One", 4),
                variant("shoulder-bag", "Black", 0xFF161616, "One", 6),
            ),
            rating = 4.5,
            reviewsCount = 73,
            tags = listOf("bag", "leather", "gift"),
            isNew = true,
            rank = 10,
            created = 1_761_200_000_000,
        ),
        product(
            id = "oval-sun",
            name = "Oval Sunglasses",
            brand = "Harbour",
            categoryId = "accessories",
            price = 320_000,
            compareAt = 390_000,
            description = "A thin metal oval with mineral lenses and a soft case. The shape is slightly oversized without feeling like a costume.",
            details = listOf("Mineral lenses", "Acetate tips", "Includes a case"),
            images = listOf(photo("1572635196237-14b3f281503f"), photo("1511499767150-a48a237f0083")),
            variants = listOf(
                variant("oval-sun", "Gold", 0xFFC6A15B, "One", 7),
                variant("oval-sun", "Ink", 0xFF1C1A17, "One", 3),
            ),
            rating = 4.3,
            reviewsCount = 39,
            tags = listOf("sunglasses", "summer"),
            isNew = false,
            rank = 12,
            created = 1_753_000_000_000,
        ),
        product(
            id = "minimal-watch",
            name = "Minimal Watch",
            brand = "Harbour",
            categoryId = "accessories",
            price = 899_000,
            compareAt = 1_099_000,
            description = "A small dial, a brushed case, and a leather strap that wears in quickly. No date window, no extra markings.",
            details = listOf("Japanese quartz movement", "Sapphire crystal", "36 mm case"),
            images = listOf(photo("1523275335684-37898b6baf30"), photo("1524805444758-089113d48a6d")),
            variants = listOf(
                variant("minimal-watch", "Silver", 0xFFD5D5D2, "One", 4),
                variant("minimal-watch", "Black", 0xFF161616, "One", 2),
            ),
            rating = 4.9,
            reviewsCount = 156,
            tags = listOf("watch", "gift", "leather"),
            isNew = false,
            rank = 11,
            created = 1_750_000_000_000,
        ),
        product(
            id = "form-bottle",
            name = "Form Bottle",
            brand = "Still",
            categoryId = "lifestyle",
            price = 129_000,
            compareAt = 159_000,
            description = "A powder-coated steel bottle with a quiet shape and a leak-resistant lid. Made to live on a desk as much as in a bag.",
            details = listOf("Double-wall steel", "750 ml", "Powder coat"),
            images = listOf(photo("1602143407151-7111542de6e8"), photo("1523362628745-0c100150b504")),
            variants = listOf(
                variant("form-bottle", "Stone", 0xFFB7A99A, "750 ml", 12),
                variant("form-bottle", "Black", 0xFF161616, "750 ml", 9),
            ),
            rating = 4.6,
            reviewsCount = 88,
            tags = listOf("bottle", "desk", "everyday"),
            isNew = false,
            rank = 13,
            created = 1_749_000_000_000,
        ),
        product(
            id = "ceramic-cup",
            name = "Ceramic Cup Set",
            brand = "Still",
            categoryId = "lifestyle",
            price = 220_000,
            compareAt = null,
            description = "A pair of stoneware cups with a satin glaze. The handle is small and the wall is thick enough to keep tea warm.",
            details = listOf("Set of two", "Stoneware", "Dishwasher safe"),
            images = listOf(photo("1514228742587-6b1558fcca3d"), photo("1577937927133-66ef06acdf18")),
            variants = listOf(
                variant("ceramic-cup", "Bone", 0xFFE8E0D4, "Set", 6),
                variant("ceramic-cup", "Moss", 0xFF6E7A62, "Set", 0),
            ),
            rating = 4.7,
            reviewsCount = 57,
            tags = listOf("home", "gift", "ceramic"),
            isNew = true,
            rank = 14,
            created = 1_762_300_000_000,
        ),
    )

    val heroImage: String = photo("1469334031218-e382a71b716b")
    val editorialImage: String = photo("1441984904996-e0b6ba687e04")

    val notifications: List<AppNotification> = listOf(
        AppNotification("n1", "Your order is confirmed", "NC-10428 is packed and moving through the studio.", "Yesterday", "order"),
        AppNotification("n2", "A new edit is in", "Evening layers and a few quiet accessories just landed.", "2 days ago", "edit"),
        AppNotification("n3", "WELCOME is waiting", "₹500 off your first order over ₹2,000. Simulated checkout only.", "This week", "offer"),
        AppNotification("n4", "Delivery window", "Standard delivery is free over ₹5,000 in this demo.", "This week", "order"),
        AppNotification("n5", "Flash deals every six hours", "A fresh set of markdowns drops four times a day. Check the home tab.", "This week", "offer"),
        AppNotification("n6", "Your wishlist moved", "A piece you saved is now on sale.", "Last week", "offer"),
    )

    /** Hero carousel slides. */
    val banners: List<Banner> = listOf(
        Banner("b1", "THE EVENING EDIT", "Good things.\nBetter days.", "Layers, linen and quiet tailoring.", heroImage, "Shop the edit", BannerTarget.Collection),
        Banner("b2", "FOOTWEAR WEEK", "Walk softer.", "Runners and loafers with a quiet profile.", photo("1549298916-b41d501d3772"), "Shop footwear", BannerTarget.CategoryTarget("footwear", "Footwear")),
        Banner("b3", "UP TO 25% OFF", "The markdown.", "Fresh flash deals every six hours.", editorialImage, "See offers", BannerTarget.Offers),
        Banner("b4", "OBJECT OF THE WEEK", "The minimal watch.", "Sapphire glass, Italian leather strap.", photo("1523275335684-37898b6baf30"), "View piece", BannerTarget.ProductTarget("minimal-watch")),
    )

    /** Products in the flash sale: everything with a compare-at price. */
    val flashSaleIds: List<String> get() = products.filter { it.compareAtPrice != null }.sortedBy { it.featuredRank }.map { it.id }

    /** Builds a product, appending the shared delivery note to its details. */
    private fun product(
        id: String,
        name: String,
        brand: String,
        categoryId: String,
        price: Long,
        compareAt: Long?,
        description: String,
        details: List<String>,
        images: List<String>,
        variants: List<ProductVariant>,
        rating: Double,
        reviewsCount: Int,
        tags: List<String>,
        isNew: Boolean,
        rank: Int,
        created: Long,
    ) = Product(
        id = id,
        name = name,
        brand = brand,
        categoryId = categoryId,
        price = price,
        compareAtPrice = compareAt,
        description = description,
        details = details + "Free standard delivery on orders over ₹5,000.",
        images = images,
        variants = variants,
        rating = rating,
        reviewCount = reviewsCount,
        reviews = reviews(id, name),
        tags = tags,
        isNew = isNew,
        featuredRank = rank,
        createdAt = created,
    )

    /** Standard shoe size run for each colour; the largest size of the first colour is sold out. */
    private fun shoeVariants(id: String, vararg colors: Pair<String, Long>): List<ProductVariant> =
        colors.flatMap { (color, hex) ->
            listOf("7", "8", "9", "10").mapIndexed { index, size ->
                variant(id, color, hex, size, stock = if (index == 3 && color == colors.first().first) 0 else 5 - index)
            }
        }
}
