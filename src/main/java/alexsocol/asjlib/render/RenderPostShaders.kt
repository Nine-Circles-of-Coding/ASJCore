package alexsocol.asjlib.render

import alexsocol.asjlib.eventForge
import cpw.mods.fml.common.eventhandler.SubscribeEvent
import cpw.mods.fml.relauncher.*
import net.minecraft.client.Minecraft
import net.minecraftforge.client.event.RenderWorldLastEvent

object RenderPostShaders {
	
	var allowShaders = true
	
	val shaders = ArrayList<ShadedObject>()
	private var shadersDirty = false
	private var lastSortedSize = 0
	private var renderObjectMaterialID = 0
	
	val nextAvailableRenderObjectMaterialID: Int
		get() = renderObjectMaterialID++
	
	init {
		eventForge()
	}
	
	fun registerShadedObject(renobj: ShadedObject) {
		shaders.add(renobj)
		shadersDirty = true
	}
	
	@SubscribeEvent
	@SideOnly(Side.CLIENT)
	fun onWorldLastRender(e: RenderWorldLastEvent) {
		dispatchObjects()
	}
	
	fun dispatchObjects() {
		if (shaders.isEmpty()) return
		if (shadersDirty || shaders.size != lastSortedSize) {
			shaders.sort()
			lastSortedSize = shaders.size
			shadersDirty = false
		}
		
		var post = false
		var prevShader = 0
		var prevMaterial = -1
		var prevObj: ShadedObject? = null
		var prevTexture: Any? = null
		
		for (i in 0 until shaders.size) {
			val obj = shaders[i]
			if (obj.translations.isEmpty()) continue
			if (post && obj.materialID != prevObj!!.materialID) {
				prevObj.postRender()
			}
			if (obj.shaderID != prevShader) {
				if (allowShaders) ASJShaderHelper.useShader(obj.shaderID)
				prevShader = obj.shaderID
			}
			if (obj.materialID != prevMaterial) {
				obj.preRender()
				prevMaterial = obj.materialID
			}
			
			val ot = obj.texture
			if (ot != null && ot !== prevTexture) {
				if (ot is ResourceLocationAnimated)
					ot.bind()
				else
					Minecraft.getMinecraft().renderEngine.bindTexture(ot)
				prevTexture = ot
			}
			
			obj.doRender()
			obj.translations.clear()
			prevObj = obj
			post = true
		}
		if (post) prevObj!!.postRender()
		
		if (prevShader != 0 && allowShaders) ASJShaderHelper.releaseShader()
	}
}