package com.gitaapp.data.api

import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Streaming
import retrofit2.http.Url

interface GithubApiService {
    @GET("repos/harshal20m/BhagwatGita/releases/latest")
    suspend fun getLatestRelease(): GithubRelease

    @Streaming
    @GET
    suspend fun download(@Url url: String): ResponseBody
}

data class GithubRelease(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("body") val body: String?,
    @SerializedName("assets") val assets: List<GithubAsset>?
)

data class GithubAsset(
    @SerializedName("name") val name: String,
    @SerializedName("size") val size: Long,
    /** Like "sha256:9e53…". Older releases have none. */
    @SerializedName("digest") val digest: String?,
    @SerializedName("browser_download_url") val downloadUrl: String
)
