package dev.betterclient.patches.extension

import android.app.Activity
import android.app.Application

object Main {
    val queryConstantsClass = Class.forName("com.nothing.base.protocol.constant.ProtocolConstant\$Query")
    val getCustomEqValueCmd = queryConstantsClass
        .getField("GET_CUSTOM_EQ_VALUE")
        .getInt(null)

    private val twsDeviceClass = Class.forName("com.nothing.protocol.device.TWSDevice")
    private val twsDeviceBuilderClass = Class.forName("com.nothing.protocol.device.TWSDeviceBuilder")

    private val forretressDevices = setOf(
        "com.nothing.forretress.core.device.IOTForretressGreen",
        "com.nothing.forretress.core.device.IOTForretressBlack",
        "com.nothing.forretress.core.device.IOTForretressWhite",
    )

    @JvmStatic
    fun fixEqPayload(payload: ByteArray?): ByteArray? {
        if (payload == null || payload.size < 2) return payload
        var count = payload[1].toInt() and 0xff
        if (count == 0) count = 3
        val expected = 6 + count * 13
        val missing = expected - payload.size
        if (missing !in 1..4) return payload
        val fixed = payload.copyOf(expected)
        val quality = byteArrayOf(0x00, 0x00, 0x80.toByte(), 0x3f)
        System.arraycopy(quality, 4 - missing, fixed, payload.size, missing)
        return fixed
    }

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

    private fun isForretress(device: Any?): Boolean {
        return runCatching {
            val address = device?.javaClass?.getMethod("getAddress")?.invoke(device) as? String
                ?: return false
            val managerClass = Class.forName("com.nothing.device.IOTDeviceManager")
            val manager = managerClass.getField("INSTANCE").get(null)
            val iotDevice = managerClass.getMethod("getIOTDeviceByMacAddress", String::class.java).invoke(manager, address)
            iotDevice?.javaClass?.getMethod("getProductId")?.invoke(iotDevice) == "B175"
        }.getOrDefault(false)
    }

    private fun eqPayload(type: Int): ByteArray {
        return runCatching {
            Class.forName("com.nothing.base.util.ext.DataExtKt")
                .getMethod(
                    "toByteArray\$default",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Any::class.java,
                )
                .invoke(null, type, 0, 1, null) as ByteArray
        }.getOrElse { byteArrayOf(type.toByte()) }
    }

    private fun buildEqModeBuilder(device: Any?, type: Int, setCommand: Int, getCommand: Int): Any {
        val builder = twsDeviceBuilderClass.getConstructor(twsDeviceClass).newInstance(device)
        twsDeviceBuilderClass.getMethod("setSetCommand", Int::class.javaPrimitiveType).invoke(builder, setCommand)
        twsDeviceBuilderClass.getMethod("setSetPayload", ByteArray::class.java).invoke(builder, eqPayload(type))
        twsDeviceBuilderClass.getMethod("getCommand", Int::class.javaPrimitiveType).invoke(builder, getCommand)
        return builder
    }

    @JvmStatic
    fun eQMode(device: Any?, type: Int): Any {
        return if (isForretress(device)) {
            buildEqModeBuilder(device, type, 0xf01d, 0xc050)
        } else {
            buildEqModeBuilder(device, type, 0xf010, 0xc01f)
        }
    }

    @JvmStatic
    fun forretressSimpleEQItems(original: List<*>, isSystemPage: Boolean): List<*> {
        return runCatching {
            val globalsClass = Class.forName("com.nothing.base.util.AppGlobals")
            val globals = globalsClass.getField("INSTANCE").get(null)
            val application = globalsClass.getMethod("get").invoke(globals) as Application
            val vmClass = Class.forName("com.nothing.forretress.core.equalizer.EqualizerViewModel")
            val viewModel = vmClass.getConstructor(Application::class.java).newInstance(application)
            Class.forName("com.nothing.earbase.equalizer.viewmodel.BaseEqualizerViewModel")
                .getMethod("setSystemPage", Boolean::class.javaPrimitiveType)
                .invoke(viewModel, isSystemPage)
            vmClass.getMethod("initSoundTypes").invoke(viewModel)
            vmClass.getMethod("getEqualizerTypes").invoke(viewModel) as List<*>
        }.getOrDefault(original)
    }
}