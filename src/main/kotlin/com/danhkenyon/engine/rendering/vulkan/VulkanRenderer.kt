package com.danhkenyon.engine.rendering.vulkan

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.*
import com.danhkenyon.engine.window.vulkan.VulkanWindow
import org.lwjgl.glfw.GLFWVulkan.glfwGetRequiredInstanceExtensions
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.*
import org.lwjgl.vulkan.KHRSurface.*
import org.lwjgl.vulkan.KHRSwapchain.*
import org.lwjgl.vulkan.VK10.*

/**
 * Vulkan 1.0 swapchain renderer. This implementation owns instance/device/surface,
 * swapchain images, render pass, framebuffers, command buffers and frame sync.
 * The current render pass clears and presents; Vulkan mesh pipelines are a follow-up.
 */
class VulkanRenderer : Renderer {
    override var state = RendererState.NEW
        private set
    override var capabilities: RendererCapabilities? = null
        private set
    private var context: RenderContext? = null
    private var instance: VkInstance? = null
    private var surface = VK_NULL_HANDLE
    private var physical: VkPhysicalDevice? = null
    private var device: VkDevice? = null
    private var graphicsQueue: VkQueue? = null
    private var presentQueue: VkQueue? = null
    private var graphicsFamily = -1
    private var presentFamily = -1
    private var swapchain = VK_NULL_HANDLE
    private var format = VK_FORMAT_UNDEFINED
    private var depthFormat = VK_FORMAT_UNDEFINED
    private var width = 0
    private var height = 0
    private var lastFramebufferWidth = -1
    private var lastFramebufferHeight = -1
    private var renderPass = VK_NULL_HANDLE
    private var commandPool = VK_NULL_HANDLE
    private val images = mutableListOf<Long>()
    private val views = mutableListOf<Long>()
    private val depthImages = mutableListOf<Long>()
    private val depthMemories = mutableListOf<Long>()
    private val depthViews = mutableListOf<Long>()
    private val framebuffers = mutableListOf<Long>()
    private val commands = mutableListOf<VkCommandBuffer>()
    private val imageAvailable = LongArray(FRAMES)
    private val renderFinished = LongArray(FRAMES)
    private val fences = LongArray(FRAMES)
    private var imagesInFlight = LongArray(0)
    private var frame = 0
    private var imageIndex = 0
    private var activeFrame = false

    override fun initialize(context: RenderContext) {
        check(state == RendererState.NEW)
        require(context.config.renderAPI == RenderAPI.VULKAN)
        require(context.window is VulkanWindow && context.window.isCreated)
        this.context = context
        state = RendererState.INITIALIZING
        try {
            createInstance()
            surface = (context.window as VulkanWindow).createSurface(checkNotNull(instance))
            selectDevice()
            createDevice()
            createSwapchain()
            createViews()
            createDepthResources()
            createRenderPass()
            createFramebuffers()
            createCommands()
            createSync()
            val properties = VkPhysicalDeviceProperties.calloc()
            try {
                vkGetPhysicalDeviceProperties(checkNotNull(physical), properties)
                capabilities = RendererCapabilities(
                    RenderAPI.VULKAN, "1.0", "Vulkan", properties.deviceNameString(),
                    context.config.window.vsync, true, true, true,
                    properties.limits().maxImageDimension2D()
                )
                context.engine.logger.info("Vulkan renderer initialised: ${properties.deviceNameString()}")
            } finally { properties.free() }
            state = RendererState.READY
        } catch (failure: Throwable) {
            state = RendererState.FAILED
            release()
            this.context = null
            throw failure
        }
    }

    private fun createInstance() = MemoryStack.stackPush().use { s ->
        val extensions = glfwGetRequiredInstanceExtensions()
            ?: error("GLFW did not return Vulkan surface extensions.")
        val app = VkApplicationInfo.calloc(s).sType(VK_STRUCTURE_TYPE_APPLICATION_INFO)
            .pApplicationName(s.UTF8("NexusEngine")).applicationVersion(VK_MAKE_VERSION(0, 1, 0))
            .pEngineName(s.UTF8("NexusEngine")).engineVersion(VK_MAKE_VERSION(0, 1, 0))
            .apiVersion(VK_API_VERSION_1_0)
        val info = VkInstanceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
            .pApplicationInfo(app).ppEnabledExtensionNames(extensions)
        val out = s.mallocPointer(1)
        checkVk(vkCreateInstance(info, null, out), "create instance")
        instance = VkInstance(out[0], info)
    }

    private fun selectDevice() = MemoryStack.stackPush().use outerStack@ { stack ->
        val count = stack.ints(0)
        checkVk(vkEnumeratePhysicalDevices(checkNotNull(instance), count, null), "enumerate physical devices")
        require(count[0] > 0) { "No Vulkan physical devices are available." }

        val handles = stack.mallocPointer(count[0])
        checkVk(vkEnumeratePhysicalDevices(checkNotNull(instance), count, handles), "read physical devices")

        for (n in 0 until count[0]) {
            val candidate = VkPhysicalDevice(handles[n], checkNotNull(instance))

            // Keep per-device queries on a nested stack so temporary allocations from
            // one candidate cannot accumulate while the next candidate is inspected.
            MemoryStack.stackPush().use deviceStack@ { deviceStack ->
                val queueCount = deviceStack.ints(0)
                vkGetPhysicalDeviceQueueFamilyProperties(candidate, queueCount, null)
                if (queueCount[0] <= 0) return@deviceStack

                val queues = VkQueueFamilyProperties.calloc(queueCount[0], deviceStack)
                vkGetPhysicalDeviceQueueFamilyProperties(candidate, queueCount, queues)
                var graphics = -1
                var present = -1
                val supported = deviceStack.ints(VK_FALSE)
                for (i in 0 until queueCount[0]) {
                    if (queues[i].queueCount() > 0 &&
                        (queues[i].queueFlags() and VK_QUEUE_GRAPHICS_BIT) != 0
                    ) {
                        graphics = i
                    }
                    supported.put(0, VK_FALSE)
                    val surfaceResult = vkGetPhysicalDeviceSurfaceSupportKHR(candidate, i, surface, supported)
                    if (surfaceResult == VK_SUCCESS && supported[0] == VK_TRUE) present = i
                }
                if (graphics < 0 || present < 0) return@deviceStack

                val extensionCount = deviceStack.ints(0)
                checkVk(
                    vkEnumerateDeviceExtensionProperties(
                        candidate, null as java.nio.ByteBuffer?, extensionCount, null
                    ),
                    "query device extensions"
                )
                // A physical device normally exposes only a small number of extensions.
                // Treat an implausible count as a driver/API failure instead of attempting
                // an unbounded native allocation on LWJGL's small per-thread stack.
                require(extensionCount[0] in 0..4096) {
                    "Physical device reported an invalid Vulkan extension count: ${extensionCount[0]}."
                }

                if (extensionCount[0] == 0) return@deviceStack

                // Extension properties are short-lived but can be allocated off-stack;
                // this also avoids exhausting MemoryStack on drivers with large lists.
                val extensions = VkExtensionProperties.calloc(extensionCount[0])
                val supportsSwapchain = try {
                    checkVk(
                        vkEnumerateDeviceExtensionProperties(
                            candidate, null as java.nio.ByteBuffer?, extensionCount, extensions
                        ),
                        "read device extensions"
                    )
                    (0 until extensionCount[0]).any {
                        extensions[it].extensionNameString() == VK_KHR_SWAPCHAIN_EXTENSION_NAME
                    }
                } finally {
                    extensions.free()
                }
                if (!supportsSwapchain) return@deviceStack

                physical = candidate
                graphicsFamily = graphics
                presentFamily = present
            }

            if (physical != null) return@outerStack
        }

        error("No Vulkan device supports graphics, presentation and VK_KHR_swapchain.")
    }

    private fun createDevice() = MemoryStack.stackPush().use { s ->
        val families = intArrayOf(graphicsFamily, presentFamily).distinct()
        val priority = s.floats(1f)
        val queues = VkDeviceQueueCreateInfo.calloc(families.size, s)
        families.forEachIndexed { i, family ->
            queues[i].sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO).queueFamilyIndex(family).pQueuePriorities(priority)
        }
        val info = VkDeviceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
            .pQueueCreateInfos(queues).pEnabledFeatures(VkPhysicalDeviceFeatures.calloc(s))
            .ppEnabledExtensionNames(s.pointers(s.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME)))
        val out = s.mallocPointer(1)
        checkVk(vkCreateDevice(checkNotNull(physical), info, null, out), "create logical device")
        val d = VkDevice(out[0], checkNotNull(physical), info)
        device = d
        val q = s.mallocPointer(1)
        vkGetDeviceQueue(d, graphicsFamily, 0, q); graphicsQueue = VkQueue(q[0], d)
        vkGetDeviceQueue(d, presentFamily, 0, q); presentQueue = VkQueue(q[0], d)
    }

    private fun createSwapchain() = MemoryStack.stackPush().use { s ->
        val window = checkNotNull(context).window
        require(window.framebufferWidth > 0 && window.framebufferHeight > 0) {
            "Cannot create a Vulkan swapchain for a zero-sized framebuffer."
        }
        val p = checkNotNull(physical)
        val caps = VkSurfaceCapabilitiesKHR.calloc(s)
        checkVk(vkGetPhysicalDeviceSurfaceCapabilitiesKHR(p, surface, caps), "query surface capabilities")
        val fc = s.ints(0)
        checkVk(vkGetPhysicalDeviceSurfaceFormatsKHR(p, surface, fc, null), "query surface formats")
        require(fc[0] > 0) { "Surface has no supported formats." }
        val formats = VkSurfaceFormatKHR.calloc(fc[0], s)
        checkVk(vkGetPhysicalDeviceSurfaceFormatsKHR(p, surface, fc, formats), "read surface formats")
        var chosenFormat = formats[0].format()
        var colorSpace = formats[0].colorSpace()
        if (fc[0] == 1 && chosenFormat == VK_FORMAT_UNDEFINED) {
            chosenFormat = VK_FORMAT_B8G8R8A8_SRGB
            colorSpace = VK_COLOR_SPACE_SRGB_NONLINEAR_KHR
        } else {
            for (i in 0 until fc[0]) {
                if (formats[i].format() == VK_FORMAT_B8G8R8A8_SRGB &&
                    formats[i].colorSpace() == VK_COLOR_SPACE_SRGB_NONLINEAR_KHR
                ) {
                    chosenFormat = formats[i].format()
                    colorSpace = formats[i].colorSpace()
                    break
                }
            }
        }
        val mc = s.ints(0)
        checkVk(vkGetPhysicalDeviceSurfacePresentModesKHR(p, surface, mc, null), "query present modes")
        require(mc[0] > 0) { "Surface has no supported presentation modes." }
        val modes = s.mallocInt(mc[0])
        checkVk(vkGetPhysicalDeviceSurfacePresentModesKHR(p, surface, mc, modes), "read present modes")
        var presentMode = VK_PRESENT_MODE_FIFO_KHR
        if (!checkNotNull(context).config.window.vsync) for (i in 0 until mc[0]) {
            if (modes[i] == VK_PRESENT_MODE_MAILBOX_KHR) presentMode = VK_PRESENT_MODE_MAILBOX_KHR
            else if (modes[i] == VK_PRESENT_MODE_IMMEDIATE_KHR && presentMode == VK_PRESENT_MODE_FIFO_KHR) presentMode = VK_PRESENT_MODE_IMMEDIATE_KHR
        }
        val current = caps.currentExtent()
        width = if (current.width() != -1) current.width() else window.framebufferWidth.coerceIn(caps.minImageExtent().width(), caps.maxImageExtent().width())
        height = if (current.height() != -1) current.height() else window.framebufferHeight.coerceIn(caps.minImageExtent().height(), caps.maxImageExtent().height())
        require((caps.supportedUsageFlags() and VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT) != 0) {
            "The Vulkan surface does not support color-attachment swapchain images."
        }
        val count = (caps.minImageCount() + 1).let {
            if (caps.maxImageCount() > 0) minOf(it, caps.maxImageCount()) else it
        }
        val compositeAlpha = chooseCompositeAlpha(caps.supportedCompositeAlpha())
        val sharing = s.ints(graphicsFamily, presentFamily)
        val info = VkSwapchainCreateInfoKHR.calloc(s).sType(VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR)
            .surface(surface).minImageCount(count).imageFormat(chosenFormat).imageColorSpace(colorSpace)
            .imageArrayLayers(1).imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT).preTransform(caps.currentTransform())
            .compositeAlpha(compositeAlpha).presentMode(presentMode).clipped(true)
        info.imageExtent().width(width).height(height)
        if (graphicsFamily != presentFamily) info.imageSharingMode(VK_SHARING_MODE_CONCURRENT).pQueueFamilyIndices(sharing)
        else info.imageSharingMode(VK_SHARING_MODE_EXCLUSIVE)
        val out = s.mallocLong(1)
        checkVk(vkCreateSwapchainKHR(checkNotNull(device), info, null, out), "create swapchain")
        swapchain = out[0]
        format = chosenFormat
        lastFramebufferWidth = window.framebufferWidth
        lastFramebufferHeight = window.framebufferHeight
        val imageCount = s.ints(0)
        checkVk(vkGetSwapchainImagesKHR(checkNotNull(device), swapchain, imageCount, null), "query swapchain images")
        require(imageCount[0] > 0) { "Vulkan created a swapchain without images." }
        val imageHandles = s.mallocLong(imageCount[0])
        checkVk(vkGetSwapchainImagesKHR(checkNotNull(device), swapchain, imageCount, imageHandles), "read swapchain images")
        images.clear()
        for (i in 0 until imageCount[0]) images += imageHandles[i]
        imagesInFlight = LongArray(imageCount[0])
    }

    private fun createViews() = MemoryStack.stackPush().use { s ->
        for (image in images) {
            val info = VkImageViewCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO)
                .image(image).viewType(VK_IMAGE_VIEW_TYPE_2D).format(format)
            info.components().r(VK_COMPONENT_SWIZZLE_IDENTITY).g(VK_COMPONENT_SWIZZLE_IDENTITY).b(VK_COMPONENT_SWIZZLE_IDENTITY).a(VK_COMPONENT_SWIZZLE_IDENTITY)
            info.subresourceRange().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1)
            val out = s.mallocLong(1)
            checkVk(vkCreateImageView(checkNotNull(device), info, null, out), "create image view")
            views += out[0]
        }
    }

    private fun createDepthResources() = MemoryStack.stackPush().use { s ->
        val p = checkNotNull(physical)
        val formatProperties = VkFormatProperties.calloc(s)
        val candidates = intArrayOf(
            VK_FORMAT_D32_SFLOAT,
            VK_FORMAT_D32_SFLOAT_S8_UINT,
            VK_FORMAT_D24_UNORM_S8_UINT
        )
        depthFormat = candidates.firstOrNull { candidate ->
            vkGetPhysicalDeviceFormatProperties(p, candidate, formatProperties)
            (formatProperties.optimalTilingFeatures() and VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT) != 0
        } ?: error("The selected Vulkan device has no supported depth attachment format.")

        val memoryProperties = VkPhysicalDeviceMemoryProperties.calloc(s)
        vkGetPhysicalDeviceMemoryProperties(p, memoryProperties)

        repeat(images.size) {
            val imageInfo = VkImageCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO)
                .imageType(VK_IMAGE_TYPE_2D).format(depthFormat)
                .mipLevels(1).arrayLayers(1).samples(VK_SAMPLE_COUNT_1_BIT)
                .tiling(VK_IMAGE_TILING_OPTIMAL).usage(VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT)
                .sharingMode(VK_SHARING_MODE_EXCLUSIVE).initialLayout(VK_IMAGE_LAYOUT_UNDEFINED)
            imageInfo.extent().width(width).height(height).depth(1)

            val imageOut = s.mallocLong(1)
            checkVk(vkCreateImage(checkNotNull(device), imageInfo, null, imageOut), "create depth image")
            val image = imageOut[0]
            depthImages += image

            val requirements = VkMemoryRequirements.calloc(s)
            vkGetImageMemoryRequirements(checkNotNull(device), image, requirements)
            val compatibleMemoryTypes = (0 until memoryProperties.memoryTypeCount()).filter { index ->
                (requirements.memoryTypeBits() and (1 shl index)) != 0
            }
            val memoryType = compatibleMemoryTypes.firstOrNull { index ->
                (memoryProperties.memoryTypes(index).propertyFlags() and VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT) != 0
            } ?: compatibleMemoryTypes.firstOrNull()
                ?: error("No compatible memory type is available for Vulkan depth images.")

            val allocation = VkMemoryAllocateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                .allocationSize(requirements.size()).memoryTypeIndex(memoryType)
            val memoryOut = s.mallocLong(1)
            checkVk(vkAllocateMemory(checkNotNull(device), allocation, null, memoryOut), "allocate depth image memory")
            val memory = memoryOut[0]
            depthMemories += memory
            checkVk(vkBindImageMemory(checkNotNull(device), image, memory, 0), "bind depth image memory")

            val aspect = VK_IMAGE_ASPECT_DEPTH_BIT or
                if (depthFormat == VK_FORMAT_D32_SFLOAT_S8_UINT || depthFormat == VK_FORMAT_D24_UNORM_S8_UINT) {
                    VK_IMAGE_ASPECT_STENCIL_BIT
                } else 0
            val viewInfo = VkImageViewCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO)
                .image(image).viewType(VK_IMAGE_VIEW_TYPE_2D).format(depthFormat)
            viewInfo.subresourceRange().aspectMask(aspect).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1)
            val viewOut = s.mallocLong(1)
            checkVk(vkCreateImageView(checkNotNull(device), viewInfo, null, viewOut), "create depth image view")
            depthViews += viewOut[0]
        }
    }

    private fun createRenderPass() = MemoryStack.stackPush().use { s ->
        val attachments = VkAttachmentDescription.calloc(2, s)
        attachments[0].format(format).samples(VK_SAMPLE_COUNT_1_BIT).loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR)
            .storeOp(VK_ATTACHMENT_STORE_OP_STORE).stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
            .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE).initialLayout(VK_IMAGE_LAYOUT_UNDEFINED)
            .finalLayout(VK_IMAGE_LAYOUT_PRESENT_SRC_KHR)
        attachments[1].format(depthFormat).samples(VK_SAMPLE_COUNT_1_BIT).loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR)
            .storeOp(VK_ATTACHMENT_STORE_OP_DONT_CARE).stencilLoadOp(VK_ATTACHMENT_LOAD_OP_DONT_CARE)
            .stencilStoreOp(VK_ATTACHMENT_STORE_OP_DONT_CARE).initialLayout(VK_IMAGE_LAYOUT_UNDEFINED)
            .finalLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)

        val color = VkAttachmentReference.calloc(1, s)
        color[0].attachment(0).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
        val depth = VkAttachmentReference.calloc(s)
            .attachment(1).layout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
        val subpass = VkSubpassDescription.calloc(1, s)
        subpass[0].pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
            .colorAttachmentCount(1).pColorAttachments(color).pDepthStencilAttachment(depth)
        val dependency = VkSubpassDependency.calloc(1, s)
        dependency[0].srcSubpass(VK_SUBPASS_EXTERNAL).dstSubpass(0)
            .srcStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT)
            .dstStageMask(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT or VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT)
            .dstAccessMask(VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT or VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT)
        val info = VkRenderPassCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO)
            .pAttachments(attachments).pSubpasses(subpass).pDependencies(dependency)
        val out = s.mallocLong(1)
        checkVk(vkCreateRenderPass(checkNotNull(device), info, null, out), "create render pass")
        renderPass = out[0]
    }

    private fun createFramebuffers() = MemoryStack.stackPush().use { s ->
        require(views.size == depthViews.size) { "Swapchain color/depth image counts do not match." }
        for (i in views.indices) {
            val info = VkFramebufferCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO)
                .renderPass(renderPass).pAttachments(s.longs(views[i], depthViews[i]))
                .width(width).height(height).layers(1)
            val out = s.mallocLong(1)
            checkVk(vkCreateFramebuffer(checkNotNull(device), info, null, out), "create framebuffer")
            framebuffers += out[0]
        }
    }

    private fun createCommands() = MemoryStack.stackPush().use { s ->
        val pool = VkCommandPoolCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
            .flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT).queueFamilyIndex(graphicsFamily)
        val out = s.mallocLong(1)
        checkVk(vkCreateCommandPool(checkNotNull(device), pool, null, out), "create command pool")
        commandPool = out[0]
        val allocation = VkCommandBufferAllocateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
            .commandPool(commandPool).level(VK_COMMAND_BUFFER_LEVEL_PRIMARY).commandBufferCount(FRAMES)
        val buffers = s.mallocPointer(FRAMES)
        checkVk(vkAllocateCommandBuffers(checkNotNull(device), allocation, buffers), "allocate command buffers")
        repeat(FRAMES) { commands += VkCommandBuffer(buffers[it], checkNotNull(device)) }
    }

    private fun createSync() = MemoryStack.stackPush().use { s ->
        val semaphore = VkSemaphoreCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO)
        val fence = VkFenceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_FENCE_CREATE_INFO).flags(VK_FENCE_CREATE_SIGNALED_BIT)
        val out = s.mallocLong(1)
        repeat(FRAMES) { i ->
            checkVk(vkCreateSemaphore(checkNotNull(device), semaphore, null, out), "create acquire semaphore"); imageAvailable[i] = out[0]
            checkVk(vkCreateSemaphore(checkNotNull(device), semaphore, null, out), "create render semaphore"); renderFinished[i] = out[0]
            checkVk(vkCreateFence(checkNotNull(device), fence, null, out), "create frame fence"); fences[i] = out[0]
        }
    }

    override fun beginFrame() {
        check(state == RendererState.READY)
        val window = checkNotNull(context).window
        if (window.framebufferWidth <= 0 || window.framebufferHeight <= 0) return
        if (window.framebufferWidth != lastFramebufferWidth ||
            window.framebufferHeight != lastFramebufferHeight
        ) {
            recreateSwapchain()
            if (swapchain == VK_NULL_HANDLE) return
        }

        val d = checkNotNull(device)
        checkVk(vkWaitForFences(d, fences[frame], true, Long.MAX_VALUE), "wait for frame fence")
        MemoryStack.stackPush().use { s ->
            val index = s.ints(0)
            val acquired = vkAcquireNextImageKHR(d, swapchain, Long.MAX_VALUE, imageAvailable[frame], VK_NULL_HANDLE, index)
            if (acquired == VK_ERROR_OUT_OF_DATE_KHR) { recreateSwapchain(); return }
            check(acquired == VK_SUCCESS || acquired == VK_SUBOPTIMAL_KHR) { "Acquire swapchain image failed: $acquired" }
            imageIndex = index[0]
            if (imagesInFlight[imageIndex] != VK_NULL_HANDLE) checkVk(vkWaitForFences(d, imagesInFlight[imageIndex], true, Long.MAX_VALUE), "wait for image fence")
            imagesInFlight[imageIndex] = fences[frame]
            checkVk(vkResetFences(d, fences[frame]), "reset frame fence")
            val command = commands[frame]
            checkVk(vkResetCommandBuffer(command, 0), "reset command buffer")
            checkVk(vkBeginCommandBuffer(command, VkCommandBufferBeginInfo.calloc(s).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)), "begin command buffer")
            val settings = checkNotNull(context).settings
            val clear = VkClearValue.calloc(2, s)
            clear[0].color().float32(0, settings.clearRed).float32(1, settings.clearGreen).float32(2, settings.clearBlue).float32(3, settings.clearAlpha)
            clear[1].depthStencil().depth(1f).stencil(0)
            val area = VkRect2D.calloc(s)
            area.offset().x(0).y(0)
            area.extent().width(width).height(height)
            val pass = VkRenderPassBeginInfo.calloc(s).sType(VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO)
                .renderPass(renderPass).framebuffer(framebuffers[imageIndex])
                .renderArea(area).pClearValues(clear)
            vkCmdBeginRenderPass(command, pass, VK_SUBPASS_CONTENTS_INLINE)
            vkCmdEndRenderPass(command)
            checkVk(vkEndCommandBuffer(command), "end command buffer")
            activeFrame = true
            state = RendererState.FRAME_STARTED
        }
    }

    override fun endFrame() {
        // An out-of-date swapchain can be recreated in beginFrame without acquiring an image.
        // The engine loop still calls endFrame for that iteration, so treat it as a skipped frame.
        if (!activeFrame) return
        check(state == RendererState.FRAME_STARTED)
        MemoryStack.stackPush().use { s ->
            val wait = s.longs(imageAvailable[frame])
            val signal = s.longs(renderFinished[frame])
            val submit = VkSubmitInfo.calloc(s).sType(VK_STRUCTURE_TYPE_SUBMIT_INFO)
                .pWaitSemaphores(wait).pWaitDstStageMask(s.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT))
                .pCommandBuffers(s.pointers(commands[frame].address())).pSignalSemaphores(signal)
            checkVk(vkQueueSubmit(checkNotNull(graphicsQueue), submit, fences[frame]), "submit graphics queue")
            val present = VkPresentInfoKHR.calloc(s).sType(VK_STRUCTURE_TYPE_PRESENT_INFO_KHR)
                .pWaitSemaphores(signal).pSwapchains(s.longs(swapchain)).pImageIndices(s.ints(imageIndex))
            val result = vkQueuePresentKHR(checkNotNull(presentQueue), present)
            if (result == VK_ERROR_OUT_OF_DATE_KHR || result == VK_SUBOPTIMAL_KHR) recreateSwapchain()
            else checkVk(result, "present swapchain image")
        }
        activeFrame = false
        frame = (frame + 1) % FRAMES
        state = RendererState.READY
    }

    private fun recreateSwapchain() {
        val window = checkNotNull(context).window
        // Keep the main loop responsive while minimized; beginFrame retries when
        // GLFW reports a non-zero framebuffer size again.
        if (window.framebufferWidth <= 0 || window.framebufferHeight <= 0) return
        checkVk(vkDeviceWaitIdle(checkNotNull(device)), "wait for device before resize")
        destroySwapchain()
        createSwapchain()
        if (swapchain == VK_NULL_HANDLE) return
        createViews()
        createDepthResources()
        createRenderPass()
        createFramebuffers()
    }

    private fun destroySwapchain() {
        val d = device ?: return
        framebuffers.forEach { vkDestroyFramebuffer(d, it, null) }; framebuffers.clear()
        if (renderPass != VK_NULL_HANDLE) vkDestroyRenderPass(d, renderPass, null)
        renderPass = VK_NULL_HANDLE
        depthViews.forEach { vkDestroyImageView(d, it, null) }; depthViews.clear()
        depthImages.forEach { vkDestroyImage(d, it, null) }; depthImages.clear()
        depthMemories.forEach { vkFreeMemory(d, it, null) }; depthMemories.clear()
        views.forEach { vkDestroyImageView(d, it, null) }; views.clear()
        if (swapchain != VK_NULL_HANDLE) vkDestroySwapchainKHR(d, swapchain, null)
        swapchain = VK_NULL_HANDLE
        images.clear()
    }

    private fun release() {
        val d = device
        if (d != null) {
            vkDeviceWaitIdle(d)
            destroySwapchain()
            commands.clear()
            if (commandPool != VK_NULL_HANDLE) vkDestroyCommandPool(d, commandPool, null)
            commandPool = VK_NULL_HANDLE
            repeat(FRAMES) { i ->
                if (fences[i] != VK_NULL_HANDLE) vkDestroyFence(d, fences[i], null)
                if (renderFinished[i] != VK_NULL_HANDLE) vkDestroySemaphore(d, renderFinished[i], null)
                if (imageAvailable[i] != VK_NULL_HANDLE) vkDestroySemaphore(d, imageAvailable[i], null)
                fences[i] = VK_NULL_HANDLE; renderFinished[i] = VK_NULL_HANDLE; imageAvailable[i] = VK_NULL_HANDLE
            }
            vkDestroyDevice(d, null)
        }
        device = null; graphicsQueue = null; presentQueue = null; physical = null
        if (surface != VK_NULL_HANDLE && instance != null) vkDestroySurfaceKHR(checkNotNull(instance), surface, null)
        surface = VK_NULL_HANDLE
        instance?.let { vkDestroyInstance(it, null) }; instance = null
        capabilities = null
    }

    override fun shutdown() {
        if (state == RendererState.SHUTDOWN) return
        state = RendererState.SHUTTING_DOWN
        release()
        context = null
        state = RendererState.SHUTDOWN
    }

    private fun checkVk(result: Int, action: String) {
        check(result == VK_SUCCESS) { "Vulkan failed to $action (VkResult=$result)." }
    }

    companion object {
        private const val FRAMES = 2

        internal fun chooseCompositeAlpha(supported: Int): Int {
            val preference = intArrayOf(
                VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR,
                VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR,
                VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR,
                VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR
            )
            return preference.firstOrNull { (supported and it) != 0 }
                ?: error("Vulkan surface reports no supported composite alpha mode.")
        }
    }
}
