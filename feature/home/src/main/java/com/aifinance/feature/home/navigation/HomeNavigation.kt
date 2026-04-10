package com.aifinance.feature.home.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.aifinance.feature.home.HomeContainerScreen
import com.aifinance.feature.home.AllRecordsScreen // 必须手动添加这个导入
import java.util.UUID

const val HOME_ROUTE = "home"
const val ALL_RECORDS_ROUTE = "all_records_route"

fun NavController.navigateToHome(navOptions: NavOptions? = null) {
    navigate(HOME_ROUTE, navOptions)
}

fun NavController.navigateToAllRecords(navOptions: NavOptions? = null) {
    this.navigate(ALL_RECORDS_ROUTE, navOptions)
}

fun NavGraphBuilder.homeScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToAssetManagement: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToTransactionDetail: (UUID) -> Unit,
    onNavigateToAllRecords: () -> Unit,
    onNavigateToCreateRecord: (java.time.LocalDate) -> Unit,
    onBackClick: () -> Unit
) {

    composable(HOME_ROUTE) {
        HomeContainerScreen(
            onOpenDrawer = onOpenDrawer,
            onNavigateToAssetManagement = onNavigateToAssetManagement,
            onNavigateToStatistics = onNavigateToStatistics,
            onNavigateToTransactionDetail = onNavigateToTransactionDetail,
            onNavigateToAllRecords = onNavigateToAllRecords
        )
    }


    composable(route = ALL_RECORDS_ROUTE) {
        AllRecordsScreen(
            onBackClick = onBackClick,
            onNavigateToCreateRecord=onNavigateToCreateRecord,
            onNavigateToTransactionDetail = onNavigateToTransactionDetail
        )
    }
}