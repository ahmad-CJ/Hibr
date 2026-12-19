package com.hibr.design.data

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.hibr.design.Config

/**
 * اشتراك بريميوم عبر Google Play Billing: شهري، سنوي، ومرة واحدة (مدى الحياة).
 * الحالة تُحفظ محليًا وتُعاد مزامنتها مع Google Play عند كل تشغيل.
 */
object BillingManager : PurchasesUpdatedListener {

    var isPremium by mutableStateOf(false)
        private set
    var products by mutableStateOf<Map<String, ProductDetails>>(emptyMap())
        private set
    /** رسالة آخر عملية (للعرض). */
    var lastError by mutableStateOf("")
        private set

    private var client: BillingClient? = null
    private lateinit var appContext: Context
    private val main = Handler(Looper.getMainLooper())
    private val ids = setOf(Config.SKU_MONTHLY, Config.SKU_YEARLY, Config.SKU_LIFETIME)

    private fun prefs() = appContext.getSharedPreferences("hibr_prefs", Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        if (client != null) return
        appContext = ctx.applicationContext
        isPremium = prefs().getBoolean("premium", false)
        client = BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
        connect()
    }

    private fun connect() {
        val c = client ?: return
        if (c.isReady) return
        c.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                    refreshPurchases()
                }
            }

            override fun onBillingServiceDisconnected() {
                main.postDelayed({ connect() }, 5_000)
            }
        })
    }

    fun retry() {
        connect()
        if (client?.isReady == true) { queryProducts(); refreshPurchases() }
    }

    private fun queryProducts() {
        val c = client ?: return
        fun query(type: String, list: List<String>) {
            val params = QueryProductDetailsParams.newBuilder().setProductList(
                list.map {
                    QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(type).build()
                }
            ).build()
            c.queryProductDetailsAsync(params) { result, details ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    main.post { products = products + details.associateBy { it.productId } }
                }
            }
        }
        query(BillingClient.ProductType.SUBS, listOf(Config.SKU_MONTHLY, Config.SKU_YEARLY))
        query(BillingClient.ProductType.INAPP, listOf(Config.SKU_LIFETIME))
    }

    /** يعيد قراءة مشتريات المستخدم من Google Play (استعادة المشتريات). */
    fun refreshPurchases() {
        val c = client ?: return
        if (!c.isReady) { connect(); return }
        var pending = 2
        var found = false
        var allOk = true
        fun done() {
            pending--
            if (pending == 0 && allOk) main.post { setPremium(found) }
        }
        for (type in listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP)) {
            c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build()) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    for (p in purchases) if (handle(p)) found = true
                } else {
                    allOk = false
                }
                done()
            }
        }
    }

    /** true إن كان الشراء صالحًا ويمنح بريميوم. */
    private fun handle(p: Purchase): Boolean {
        val mine = p.products.any { it in ids }
        if (!mine) return false
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return false
        if (!p.isAcknowledged) {
            client?.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
            ) { }
        }
        return true
    }

    private fun setPremium(v: Boolean) {
        isPremium = v
        prefs().edit().putBoolean("premium", v).apply()
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            var ok = false
            for (p in purchases) if (handle(p)) ok = true
            if (ok) main.post { setPremium(true) }
        } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
            main.post { lastError = result.debugMessage }
        }
    }

    fun priceOf(id: String): String? {
        val pd = products[id] ?: return null
        return if (pd.productType == BillingClient.ProductType.SUBS) {
            pd.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
        } else {
            pd.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    fun purchase(activity: Activity, id: String): Boolean {
        val c = client ?: return false
        val pd = products[id] ?: return false
        val pParams = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(pd)
        if (pd.productType == BillingClient.ProductType.SUBS) {
            val token = pd.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return false
            pParams.setOfferToken(token)
        }
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(pParams.build())).build()
        return c.launchBillingFlow(activity, flow).responseCode == BillingClient.BillingResponseCode.OK
    }
}
