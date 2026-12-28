package com.cryptointelligence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Bg = Color(0xFF0B1020)
private val Panel = Color(0xFF151F33)
private val Mint = Color(0xFF50D6B0)
private val Muted = Color(0xFF93A4C0)
private val Red = Color(0xFFFF7185)

data class MarketCoin(
    val symbol: String,
    val price: Double,
    val change24h: Double,
    val quoteVolume: Double
)

class BinanceMarketRepository {
    private val client = OkHttpClient()

    private fun get(url: String): String {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string() ?: error("Empty response")
        }
    }

    suspend fun fetchUsdtMarkets(): List<MarketCoin> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val raw = get("https://data-api.binance.vision/api/v3/ticker/24hr")
            val json = JSONArray(raw)
            val result = ArrayList<MarketCoin>()
            for (i in 0 until json.length()) {
                val item = json.getJSONObject(i)
                val symbol = item.optString("symbol")
                if (!symbol.endsWith("USDT")) continue
                val price = item.optString("lastPrice").toDoubleOrNull() ?: continue
                val change = item.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
                val volume = item.optString("quoteVolume").toDoubleOrNull() ?: 0.0
                if (price > 0.0) result.add(MarketCoin(symbol, price, change, volume))
            }
            result.sortedByDescending { it.quoteVolume }
        }
}

class MarketViewModel : ViewModel() {
    private val repository = BinanceMarketRepository()
    var markets by mutableStateOf<List<MarketCoin>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var updatedAt by mutableStateOf("等待首次更新")
        private set
    var query by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(15_000)
            }
        }
    }

    fun setQuery(value: String) { query = value }

    fun refreshNow() {
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        try {
            val data = repository.fetchUsdtMarkets()
            markets = data
            error = null
            updatedAt = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        } catch (t: Throwable) {
            error = t.message ?: "行情暂时不可用"
        } finally {
            loading = false
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CryptoApp() }
    }
}

@Composable
fun CryptoApp(vm: MarketViewModel = viewModel()) {
    val visible = vm.markets.filter { it.symbol.contains(vm.query.trim(), ignoreCase = true) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Mint,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Bg) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CRYPTO", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("INTELLIGENCE  /  MARKET", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    Button(onClick = { vm.refreshNow() }, colors = ButtonDefaults.buttonColors(containerColor = Panel)) {
                        Text("刷新", color = Mint)
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("全市场 USDT 现货交易对", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("${vm.markets.size} 个交易对", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("自动刷新：每 15 秒 · 最近更新 ${vm.updatedAt}", color = Muted, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = vm::setQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("搜索币种，例如 BTC、ETH", color = Muted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Mint, unfocusedBorderColor = Panel,
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("资产 / 交易对", color = Muted, fontSize = 11.sp)
                    Text("最新价格       24H 涨跌", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(6.dp))

                if (vm.loading && vm.markets.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Mint)
                    }
                } else if (vm.error != null && vm.markets.isEmpty()) {
                    Text("行情加载失败：${vm.error}", color = Red, modifier = Modifier.padding(12.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(visible, key = { it.symbol }) { coin ->
                            MarketRow(coin)
                        }
                    }
                }
                vm.error?.let {
                    Text("更新异常：$it", color = Red, fontSize = 10.sp, modifier = Modifier.padding(vertical = 4.dp))
                }
                Text(
                    "数据来源：Binance 公共现货行情接口。价格仅供信息参考，不构成投资建议。",
                    color = Muted, fontSize = 9.sp, modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun MarketRow(coin: MarketCoin) {
    val positive = coin.change24h >= 0
    val changeColor = if (positive) Mint else Red
    val priceFormat = remember { DecimalFormat("#,##0.########") }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(coin.symbol.removeSuffix("USDT"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(coin.symbol, color = Muted, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$${priceFormat.format(coin.price)}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${if (positive) "+" else ""}${"%.2f".format(Locale.US, coin.change24h)}%", color = changeColor, fontSize = 12.sp)
            }
        }
    }
}
