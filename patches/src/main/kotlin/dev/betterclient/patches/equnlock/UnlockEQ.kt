package dev.betterclient.patches.equnlock

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import dev.betterclient.patches.Constants

val unlockEQ = patch(
    name = "Unlock EQ",
    description = "Unlock advanced EQ for CMF headphone pro",
    default = true
) {
    compatibleWith(Constants.COMPATIBILITY_NOTHINGX)
    extendWith("extensions/extension.mpe")

    execute {
        val isSupportAdvanceEQ = Fingerprint(
            definingClass = "Lcom/nothing/device/IOTDevice;",
            returnType = "Z",
            name = "isSupportAdvanceEQ"
        )

        isSupportAdvanceEQ.method.addInstructions(0, """
            invoke-static {p0}, Ldev/betterclient/patches/extension/Main;->spoofAdvanceEQ(Ljava/lang/Object;)Z
            move-result v0
            return v0
        """.trimIndent())

        val startEqualizer = Fingerprint(
            definingClass = "Lcom/nothing/forretress/core/device/IOTForretressAction;",
            name = "startEqualizerActivity",
            parameters = listOf("Landroid/app/Activity;"),
            returnType = "V"
        )

        startEqualizer.method.addInstructions(0, """
            invoke-static {p1}, Ldev/betterclient/patches/extension/Main;->startEqualizer(Landroid/app/Activity;)V
            return-void
        """.trimIndent())

        val protocolCommandList = Fingerprint(
            definingClass = "Lcom/nothing/elekid/core/protocol/device/ElekidProtocol;",
            name = "getCommandList",
            returnType = "Ljava/util/HashMap;"
        )

        val code = protocolCommandList.method.implementation!!.instructions.toList()
        val returnIndex = code.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
        val register = (code[returnIndex] as OneRegisterInstruction).registerA

        protocolCommandList.method.addInstructions(
            returnIndex,
            """
                invoke-static { v$register }, Ldev/betterclient/patches/extension/Main;->wrapCmdList(Ljava/util/HashMap;)Ljava/util/HashMap;
                move-result-object v$register
            """.trimIndent()
        )
    }
}