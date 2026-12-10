package com.careeradar.domain

import com.careeradar.model.GitHubConfig
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*
import java.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

/**
 * Cliente Retrofit para GitHub REST API.
 * O token é injetado via Interceptor e nunca registrado em logs (body level desabilitado).
 */
interface GitHubApiService {

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Query("ref") ref: String? = null
    ): GitHubFileResponse

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun listDirectory(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Query("ref") ref: String? = null
    ): List<GitHubFileResponse>

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    suspend fun dispatchWorkflow(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow_id") workflowId: String,
        @Body body: DispatchWorkflowRequest
    ): retrofit2.Response<Unit>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("workflow_id") workflowId: String? = null,
        @Query("status") status: String? = null,
        @Query("per_page") perPage: Int = 10
    ): WorkflowRunsResponse

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}")
    suspend fun getWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): WorkflowRun
}

@Serializable
data class GitHubFileResponse(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long,
    val url: String,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("git_url") val gitUrl: String,
    @SerialName("download_url") val downloadUrl: String? = null,
    val type: String,
    val content: String? = null,
    val encoding: String? = null
)

/**
 * Decodifica o conteúdo Base64 retornado pela API do GitHub.
 */
fun GitHubFileResponse.decodedContent(): String? {
    val c = content ?: return null
    return try {
        String(Base64.getDecoder().decode(c.replace("\n", "")))
    } catch (e: Exception) {
        null
    }
}

@Serializable
data class DispatchWorkflowRequest(
    val ref: String,
    val inputs: Map<String, String> = emptyMap()
)

@Serializable
data class WorkflowRunsResponse(
    @SerialName("total_count") val totalCount: Int,
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRun> = emptyList()
)

@Serializable
data class WorkflowRun(
    val id: Long,
    val name: String? = null,
    @SerialName("workflow_id") val workflowId: Long? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val status: String? = null, // queued, in_progress, completed
    val conclusion: String? = null, // success, failure, cancelled
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

/**
 * Factory do Retrofit com token injetado via interceptor.
 * LoggingInterceptor em BODY está desabilitado propositalmente para não vazar token.
 */
object GitHubRetrofitFactory {
    fun create(token: String): GitHubApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val original = chain.request()
                val requestBuilder = original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                chain.proceed(requestBuilder.build())
            }
            .build()

        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        return retrofit.create(GitHubApiService::class.java)
    }
}
