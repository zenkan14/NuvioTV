package com.nuvio.tv.data.zina

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.QueryMap

interface ZinaAuthApi {
    @GET(".")
    suspend fun login(
        @QueryMap parameters: Map<String, String>,
        @Header("x-user-id") userId: String,
        @Header("x-platform") platform: String,
        @Header("x-app-auth-token") appAuthToken: String?
    ): Response<ResponseBody>
}
