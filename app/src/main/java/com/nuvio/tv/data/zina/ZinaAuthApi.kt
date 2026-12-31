package com.nuvio.tv.data.zina

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.QueryMap
import retrofit2.http.Url

interface ZinaAuthApi {
    @GET(".")
    suspend fun login(
        @QueryMap parameters: Map<String, String>,
        @Header("User-Agent") userAgent: String,
        @Header("Accept-Encoding") acceptEncoding: String,
        @Header("Cache-Control") cacheControl: String,
        @Header("Pragma") pragma: String,
        @Header("Host") host: String,
        @Header("Connection") connection: String,
        @Header("x-user-id") userId: String,
        @Header("x-platform") platform: String,
        @Header("x-app-auth-token") appAuthToken: String?
    ): Response<ResponseBody>

    @GET
    suspend fun fetchContent(
        @Url url: String,
        @Header("User-Agent") userAgent: String,
        @Header("Accept-Encoding") acceptEncoding: String,
        @Header("Cache-Control") cacheControl: String,
        @Header("Pragma") pragma: String,
        @Header("Connection") connection: String,
        @Header("x-user-id") userId: String,
        @Header("x-platform") platform: String,
        @Header("x-app-auth-token") appAuthToken: String?
    ): Response<ResponseBody>
}
