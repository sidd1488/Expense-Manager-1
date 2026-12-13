package com.example.data.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object IconRegistry {
    val CATEGORY_ICON_KEYS = listOf(
        "restaurant", "cafe", "pizza", "beer", "cart", "basket", "bag-handle", "shirt",
        "car", "bus", "train", "bicycle", "airplane", "home", "bulb", "flash",
        "water", "wifi", "phone-portrait", "laptop", "medkit", "medical", "fitness", "barbell",
        "school", "book", "film", "game-controller", "musical-notes", "ticket", "gift", "paw",
        "leaf", "cut", "people", "happy", "heart", "build", "construct", "receipt",
        "shield-checkmark", "briefcase", "storefront", "trending-up", "cash", "wallet", "card", "business",
        "key", "diamond", "trophy", "rocket", "umbrella", "earth", "sparkles", "pricetag",
        "ellipsis-horizontal"
    )

    fun resolve(key: String?): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "cafe" -> Icons.Rounded.LocalCafe
        "pizza" -> Icons.Rounded.LocalPizza
        "beer" -> Icons.Rounded.LocalBar
        "cart" -> Icons.Rounded.ShoppingCart
        "basket" -> Icons.Rounded.ShoppingBasket
        "bag-handle" -> Icons.Rounded.ShoppingBag
        "shirt" -> Icons.Rounded.Checkroom
        "car" -> Icons.Rounded.DirectionsCar
        "bus" -> Icons.Rounded.DirectionsBus
        "train" -> Icons.Rounded.Train
        "bicycle" -> Icons.Rounded.DirectionsBike
        "airplane" -> Icons.Rounded.Flight
        "home" -> Icons.Rounded.Home
        "bulb" -> Icons.Rounded.Lightbulb
        "flash" -> Icons.Rounded.Bolt
        "water" -> Icons.Rounded.WaterDrop
        "wifi" -> Icons.Rounded.Wifi
        "phone-portrait" -> Icons.Rounded.PhoneAndroid
        "laptop" -> Icons.Rounded.Laptop
        "medkit", "medical" -> Icons.Rounded.MedicalServices
        "fitness", "barbell" -> Icons.Rounded.FitnessCenter
        "school" -> Icons.Rounded.School
        "book" -> Icons.Rounded.Book
        "film" -> Icons.Rounded.Movie
        "game-controller" -> Icons.Rounded.SportsEsports
        "musical-notes" -> Icons.Rounded.MusicNote
        "ticket" -> Icons.Rounded.ConfirmationNumber
        "gift" -> Icons.Rounded.CardGiftcard
        "paw" -> Icons.Rounded.Pets
        "leaf" -> Icons.Rounded.Eco
        "cut" -> Icons.Rounded.ContentCut
        "people" -> Icons.Rounded.Group
        "happy" -> Icons.Rounded.SentimentSatisfied
        "heart" -> Icons.Rounded.Favorite
        "build" -> Icons.Rounded.Build
        "construct" -> Icons.Rounded.Construction
        "receipt" -> Icons.Rounded.ReceiptLong
        "shield-checkmark" -> Icons.Rounded.VerifiedUser
        "briefcase" -> Icons.Rounded.Work
        "storefront" -> Icons.Rounded.Storefront
        "trending-up" -> Icons.Rounded.TrendingUp
        "cash" -> Icons.Rounded.Payments
        "wallet", "wallet-outline" -> Icons.Rounded.AccountBalanceWallet
        "card" -> Icons.Rounded.CreditCard
        "business" -> Icons.Rounded.AccountBalance
        "key" -> Icons.Rounded.Key
        "diamond" -> Icons.Rounded.Diamond
        "trophy" -> Icons.Rounded.EmojiEvents
        "rocket" -> Icons.Rounded.RocketLaunch
        "umbrella" -> Icons.Rounded.Umbrella
        "earth" -> Icons.Rounded.Public
        "sparkles" -> Icons.Rounded.AutoAwesome
        "pricetag", "pricetags-outline" -> Icons.Rounded.LocalOffer
        "refresh-outline" -> Icons.Rounded.Refresh
        "swap-horizontal" -> Icons.Rounded.SwapHoriz
        "layers-outline" -> Icons.Rounded.Layers
        "person-outline" -> Icons.Rounded.Person
        "calendar-outline" -> Icons.Rounded.CalendarToday
        "calendar" -> Icons.Rounded.CalendarMonth
        "time-outline" -> Icons.Rounded.Schedule
        "stats-chart" -> Icons.Rounded.BarChart
        "pie-chart" -> Icons.Rounded.PieChart
        "speedometer-outline" -> Icons.Rounded.Speed
        "search" -> Icons.Rounded.Search
        "download" -> Icons.Rounded.Download
        "cloud-download-outline" -> Icons.Rounded.CloudDownload
        "trash-outline" -> Icons.Rounded.DeleteOutline
        else -> Icons.Rounded.MoreHoriz
    }
}
