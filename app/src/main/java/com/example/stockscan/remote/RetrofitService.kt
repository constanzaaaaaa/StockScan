package com.example.stockscan.remote

import com.example.stockscan.model.Producto
import com.example.stockscan.repository.InventarioPersistido
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class InventarioRemoto(val version: Long, val datos: InventarioPersistido)
data class CambioProducto(val version: Long, val producto: Producto)
data class ReporteRemoto(val id: Long, val fecha: String, val unidades: Int, val productos: Int, val tiendas: Int)

interface InventarioApi {
    @GET("api/inventario") suspend fun obtener(): InventarioRemoto
    @PUT("api/inventario") suspend fun guardar(@Body inventario: InventarioRemoto): InventarioRemoto
    @GET("api/productos") suspend fun productos(): List<Producto>
    @POST("api/productos") suspend fun crear(@Body cambio: CambioProducto): InventarioRemoto
    @PUT("api/productos/{id}") suspend fun editar(@Path("id") id: String, @Body cambio: CambioProducto): InventarioRemoto
    @DELETE("api/productos/{id}") suspend fun eliminar(@Path("id") id: String, @Query("version") version: Long): InventarioRemoto
}

interface ReportesApi {
    @GET("api/reportes") suspend fun listar(): List<ReporteRemoto>
    @POST("api/reportes") suspend fun generar(): ReporteRemoto
}

data class ProductoExterno(
    @SerializedName("product_name") val nombre: String?,
    @SerializedName("brands") val marca: String?,
    @SerializedName("categories") val categorias: String?
)
data class RespuestaExterna(val status: Int, val product: ProductoExterno?)
interface CatalogoExternoApi {
    @GET("api/v2/product/{codigo}.json")
    suspend fun buscar(@Path("codigo") codigo: String, @Query("fields") campos: String = "product_name,brands,categories"): RespuestaExterna
}

object RetrofitService {
    private fun crear(url: String, externo: Boolean = false): Retrofit {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
        if (externo) {
            cliente.addInterceptor { cadena ->
                cadena.proceed(cadena.request().newBuilder()
                    .header("User-Agent", "StockScan/1.0 (https://github.com/constanzaaaaaa/StockScan)").build())
            }
        } else {
            cliente.addInterceptor { cadena ->
                val solicitud = cadena.request().newBuilder().apply {
                    SesionActiva.token?.let { header("Authorization", "Bearer $it") }
                }.build()
                cadena.proceed(solicitud)
            }
        }
        return Retrofit.Builder().baseUrl(url).client(cliente.build())
            .addConverterFactory(GsonConverterFactory.create()).build()
    }

    val inventario: InventarioApi by lazy { crear(com.example.stockscan.BuildConfig.INVENTARIO_URL).create(InventarioApi::class.java) }
    val auth: AuthApi by lazy { crear(com.example.stockscan.BuildConfig.INVENTARIO_URL).create(AuthApi::class.java) }
    val reportes: ReportesApi by lazy { crear(com.example.stockscan.BuildConfig.REPORTES_URL).create(ReportesApi::class.java) }
    val externo: CatalogoExternoApi by lazy {
        crear("https://world.openfoodfacts.org/", true).create(CatalogoExternoApi::class.java)
    }
}
