package com.lite.photoview.data.repository

import com.lite.photoview.data.model.AppInfo
import com.lite.photoview.data.model.AppList

interface SuperUserRepository {
    suspend fun getAppList(): Result<AppList>
    suspend fun refreshProfiles(currentApps: List<AppInfo>): Result<List<AppInfo>>
}
