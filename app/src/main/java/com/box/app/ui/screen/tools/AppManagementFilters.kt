package com.box.app.ui.screen.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.box.app.R

enum class AppManagementSortOrder {
    NameAscending,
    NameDescending,
    InstallAscending,
    InstallDescending
}

enum class AppManagementSortCriterion {
    Name,
    Install
}

enum class AppManagementAppType {
    All,
    User,
    System
}

enum class AppManagementUserFilter {
    All,
    MainOnly,
    WorkClone,
    OtherUsers
}

@Composable
fun AppManagementSortOrder.label(): String = when (this) {
    AppManagementSortOrder.NameAscending -> stringResource(R.string.app_management_sort_name_asc)
    AppManagementSortOrder.NameDescending -> stringResource(R.string.app_management_sort_name_desc)
    AppManagementSortOrder.InstallAscending -> stringResource(R.string.app_management_sort_install_asc)
    AppManagementSortOrder.InstallDescending -> stringResource(R.string.app_management_sort_install_desc)
}

@Composable
fun AppManagementSortCriterion.label(): String = when (this) {
    AppManagementSortCriterion.Name -> stringResource(R.string.app_management_sort_name)
    AppManagementSortCriterion.Install -> stringResource(R.string.app_management_sort_install)
}

fun AppManagementSortOrder.criterion(): AppManagementSortCriterion = when (this) {
    AppManagementSortOrder.NameAscending,
    AppManagementSortOrder.NameDescending -> AppManagementSortCriterion.Name
    AppManagementSortOrder.InstallAscending,
    AppManagementSortOrder.InstallDescending -> AppManagementSortCriterion.Install
}

fun AppManagementSortOrder.descending(): Boolean = when (this) {
    AppManagementSortOrder.NameDescending,
    AppManagementSortOrder.InstallDescending -> true
    AppManagementSortOrder.NameAscending,
    AppManagementSortOrder.InstallAscending -> false
}

fun appManagementSortOrder(
    criterion: AppManagementSortCriterion,
    descending: Boolean
): AppManagementSortOrder = when (criterion) {
    AppManagementSortCriterion.Name -> if (descending) {
        AppManagementSortOrder.NameDescending
    } else {
        AppManagementSortOrder.NameAscending
    }
    AppManagementSortCriterion.Install -> if (descending) {
        AppManagementSortOrder.InstallDescending
    } else {
        AppManagementSortOrder.InstallAscending
    }
}

@Composable
fun AppManagementAppType.label(): String = when (this) {
    AppManagementAppType.All -> stringResource(R.string.app_management_filter_all)
    AppManagementAppType.User -> stringResource(R.string.app_management_filter_user)
    AppManagementAppType.System -> stringResource(R.string.app_management_filter_system)
}

@Composable
fun AppManagementUserFilter.label(): String = when (this) {
    AppManagementUserFilter.All -> stringResource(R.string.app_management_filter_all_users)
    AppManagementUserFilter.MainOnly -> stringResource(R.string.app_management_filter_main_only)
    AppManagementUserFilter.WorkClone -> stringResource(R.string.app_management_filter_work_clone)
    AppManagementUserFilter.OtherUsers -> stringResource(R.string.app_management_filter_other_users)
}
