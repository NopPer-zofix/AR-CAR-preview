package com.driveview.ar.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.driveview.ar.R

internal enum class Tab(val route: NavKey, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    SearchTab(Search, R.string.nav_search, R.drawable.ic_search),
    ListingsTab(Listings, R.string.nav_listings, R.drawable.ic_list),
    ScanTab(Recognition, R.string.nav_scan, R.drawable.ic_camera)
}
