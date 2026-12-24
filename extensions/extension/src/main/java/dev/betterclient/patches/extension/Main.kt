package dev.betterclient.patches.extension

import android.app.Activity;

object Main {
    val queryConstantsClass = Class.forName("com.nothing.base.protocol.constant.ProtocolConstant\$Query")
    val getCustomEqValueCmd = queryConstantsClass
        .getField("GET_CUSTOM_EQ_VALUE")
        .getInt(null)

    private val forretressDevices = setOf(
        "com.nothing.forretress.core.device.IOTForretressGreen",
        "com.nothing.forretress.core.device.IOTForretressBlack",
        "com.nothing.forretress.core.device.IOTForretressWhite",
    )

    @JvmStatic
    fun spoofAdvanceEQ(thisObject: Any?): Boolean {
        val productId = runCatching {
            thisObject?.javaClass?.getMethod("getProductId")?.invoke(thisObject) as? String
        }.getOrNull()
        val clsName = thisObject?.javaClass?.name

        return if (productId == "B175" || clsName in forretressDevices) true else false
    }

    @JvmStatic
    fun startEqualizer(activity: Activity) {
        activity.startActivity(android.content.Intent(activity, Class.forName("com.nothing.earbase.equalizer.activity.BaseEqualiserActivity")))
    }

    @JvmStatic
    fun wrapCmdList(map: HashMap<Int, Int>): HashMap<Int, Int> {
        map[getCustomEqValueCmd] = getCustomEqValueCmd
        return map
    }
}