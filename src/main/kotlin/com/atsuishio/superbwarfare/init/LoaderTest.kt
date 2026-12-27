package com.atsuishio.superbwarfare.init

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.api.event.RegisterContainersEvent
import com.atsuishio.superbwarfare.api.event.SuperbWarfareEvents
import com.atsuishio.superbwarfare.api.physics.VehiclePhysicsModel
import com.atsuishio.superbwarfare.api.physics.VehiclePhysicsRegistry
import com.atsuishio.superbwarfare.entity.projectile.BasicProjectileEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.init.TestLoader.parseManifest
import com.atsuishio.superbwarfare.item.attachment.BasicAttachmentItem
import com.atsuishio.superbwarfare.item.gun.GeoGunItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.ModContainer
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import java.nio.file.Files
import java.nio.file.Path
import kotlin.reflect.full.createInstance

@Serializable
data class LoaderInfo(
    @SerialName("FormatVersion")
    val formatVersion: Int,
    @SerialName("Items")
    val items: Map<String, ItemRegisterInfo> = emptyMap(),
    @SerialName("Guns")
    val guns: Map<String, ItemRegisterInfo> = emptyMap(),
    @SerialName("Attachments")
    val attachments: Map<String, ItemRegisterInfo> = emptyMap(),
    @SerialName("Vehicles")
    val vehicles: Map<String, VehicleRegisterInfo> = emptyMap(),
    @SerialName("Projectiles")
    val projectiles: Map<String, ProjectileRegisterInfo> = emptyMap(),
)

@Serializable
data class ProjectileRegisterInfo(
    @SerialName("Width")
    val width: Float = 0.25f,
    @SerialName("Height")
    val height: Float = 0.25f,
)

@Serializable
data class VehicleRegisterInfo(
    @SerialName("Width")
    val width: Float,
    @SerialName("Height")
    val height: Float,
    @SerialName("CreativeContainer")
    val creativeContainer: Boolean = false,
    /** 可选显式物理模型声明（留空则由载具 JSON 自动推导）。 */
    @SerialName("PhysicsModel")
    val physicsModel: VehiclePhysicsModel? = null,
    /** 若附属模组自行注册自定义实体渲染器，设为 true 以免默认 [BasicVehicleRenderer] 覆盖。 */
    @SerialName("CustomRenderer")
    val customRenderer: Boolean = false,
)

@Serializable
data class ItemRegisterInfo(
    @SerialName("Rarity")
    val rarity: String = "common",
    @SerialName("MaxStackSize")
    val maxStackSize: Int = 64,
    @SerialName("FireResistant")
    val fireResistant: Boolean = false,
    @SerialName("Durability")
    val durability: Int? = null,
    @SerialName("ItemTabs")
    val itemTabs: List<String> = emptyList(),
)

/**
 * 「由其他 mod 的 jar 提供注册描述、由 Superb Warfare 代为注册」机制的试验实现。
 *
 * 当前行为：
 *  1. 遍历所有 mod 文件，读取 `META-INF/sbw/registry.json`；
 *  2. 扫描 mod 内的 class 文件，找出被 [TestLoaderTarget] 标注的类并加载它们
 *     —— 只读 class annotation data，不预先加载整个 jar；
 *  3. 以「描述文件所属 mod id」为命名空间注册物品、载具和投射物。
 *
 * 协议与设计约定见 `localmod/README.md`。跑通后再决定是否迁到独立的 plugin 包。
 *
 * 注意：所有运行期字符串（日志、异常）统一用英文 —— 中文在 Windows 的 GBK 控制台
 * 会被转义成乱码，而日志是给第三方看的。
 */
object TestLoader {

    /** 描述文件在 mod jar 内的位置。放 META-INF 是为了不被资源包/数据包看见或覆盖。 */
    private const val MANIFEST_PATH = "META-INF/sbw/registry.json"

    private const val FORMAT_VERSION = 1

    /**
     * ignoreUnknownKeys：协议要能向前演进，插件写了本版本不认识的字段不应该直接崩。
     * 缺字段 / 类型不对仍然会抛 SerializationException（含 MissingFieldException）。
     */
    private val JSON = Json {
        ignoreUnknownKeys = true
    }

    // TODO 正确在运行时读所有Rarity（含EnumExtensions）
    private val RARITIES by lazy {
        mapOf(
            "common" to Rarity.COMMON,
            "uncommon" to Rarity.UNCOMMON,
            "rare" to Rarity.RARE,
            "epic" to Rarity.EPIC,
            "legendary" to ModRarities.LEGENDARY,
            "superb" to ModRarities.SUPERB,
            "virtual" to ModRarities.VIRTUAL,
            "beast" to ModRarities.BEAST,
        )
    }

    /** 入口类发现用的注解类型。ASM 描述符，和 scan data 里存的形态一致。 */
    private val TARGET_ANNOTATION: Type = Type.getType(TestLoaderTarget::class.java)

    /** 命名空间 -> 该 mod 的注册声明。命名空间由 [ModContainer] 推导，不从 JSON 读。 */
    private val manifests = linkedMapOf<String, LoaderInfo>()

    /** Only successfully registered declarations contribute entries to creative tabs. */
    private val tabItems = linkedMapOf<ResourceLocation, MutableList<Item>>()

    private val vehicles = mutableListOf<EntityType<VehicleEntity>>()
    val registeredVehicles: List<EntityType<VehicleEntity>>
        get() = vehicles

    private val defaultRendererVehicles = mutableListOf<EntityType<VehicleEntity>>()
    val defaultRendererRegisteredVehicles: List<EntityType<VehicleEntity>>
        get() = defaultRendererVehicles

    private val creativeContainers = mutableListOf<EntityType<VehicleEntity>>()

    private val projectiles = mutableListOf<EntityType<BasicProjectileEntity>>()
    val registeredProjectiles: List<EntityType<BasicProjectileEntity>>
        get() = projectiles

    /** 被 [TestLoaderTarget] 标注、且成功实例化的入口类，便于后续扩展时取用。 */
    @JvmField
    val loadedEntrypoints: MutableMap<String, MutableList<Any>> = linkedMapOf()

    fun register() {
        discover()
        registerItems()
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register { tab, entries ->
            tabItems[BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab)]?.forEach { entries.accept(it) }
        }
        SuperbWarfareEvents.register(RegisterContainersEvent::class.java) { event ->
            creativeContainers.forEach { event.add(it) }
        }
    }

    private fun registerItems() {
        for ((namespace, info) in manifests) {
            registerItems(namespace, info.items)
            registerItems(namespace, info.guns) { _, properties -> GeoGunItem(properties) }
            registerItems(namespace, info.attachments) { id, properties ->
                BasicAttachmentItem(id.toString(), properties)
            }
            registerVehicles(namespace, info.vehicles)
            registerProjectiles(namespace, info.projectiles)
        }
    }

    private fun registerVehicles(namespace: String, entries: Map<String, VehicleRegisterInfo>) {
        for ((id, info) in entries) {
            val location = Mod.rl(namespace, id)
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(location)) {
                Mod.LOGGER.error("[sbw-loader] entity {} already exists, skipping {}", location, MANIFEST_PATH)
                continue
            }

            val type = ModEntities.vehicle().sized(info.width, info.height).build(location.toString())
            Registry.register(BuiltInRegistries.ENTITY_TYPE, location, type)
            vehicles += type
            if (!info.customRenderer) defaultRendererVehicles += type
            if (info.creativeContainer) creativeContainers += type
            info.physicsModel?.let { VehiclePhysicsRegistry.register(location, it) }
            Mod.LOGGER.info("[sbw-loader] registered vehicle {} (declared by mod {})", location, namespace)
        }
    }

    private fun registerProjectiles(namespace: String, entries: Map<String, ProjectileRegisterInfo>) {
        for ((id, info) in entries) {
            val location = Mod.rl(namespace, id)
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(location)) {
                Mod.LOGGER.error("[sbw-loader] entity {} already exists, skipping {}", location, MANIFEST_PATH)
                continue
            }

            val type = ModEntities.fastProjectile(::BasicProjectileEntity)
                .sized(info.width, info.height)
                .build(location.toString())
            Registry.register(BuiltInRegistries.ENTITY_TYPE, location, type)
            projectiles += type
            Mod.LOGGER.info("[sbw-loader] registered projectile {} (declared by mod {})", location, namespace)
        }
    }

    private fun registerItems(
        namespace: String,
        itemEntry: Map<String, ItemRegisterInfo>,
        itemSupplier: (ResourceLocation, Item.Properties) -> Item = { _, properties -> Item(properties) }
    ) {
        for ((id, item) in itemEntry) {
            val location = Mod.rl(namespace, id)

            // 所属 mod 自己注册了同名物品时让给它：我们只是"代注册"，不抢所有权。
            if (BuiltInRegistries.ITEM.containsKey(location)) {
                Mod.LOGGER.error(
                    "[sbw-loader] {} already exists, skipping the declaration from mod {} ({})",
                    location, namespace, MANIFEST_PATH
                )
                continue
            }

            Registry.register(BuiltInRegistries.ITEM, location,
                item.create { itemSupplier(location, it) }.also { registered ->
                    item.itemTabs.distinct().forEach { tab ->
                        tabItems.getOrPut(Mod.rl(tab)) { mutableListOf() }.add(registered)
                    }
                }
            )
            Mod.LOGGER.info("[sbw-loader] registered {} (declared by mod {})", location, namespace)
        }
    }

    private fun discover() {
        for (container in FabricLoader.getInstance().allMods) {
            val namespace = container.metadata.id

            // 自己不用这套机制，自己的物品走 ModItems。
            if (namespace == Mod.MODID) continue

            val entrypoints = scanEntrypoints(container, namespace)

            val manifestPath = container.findPath(MANIFEST_PATH).orElse(null)
            if (manifestPath == null || !Files.isRegularFile(manifestPath)) {
                if (entrypoints.isNotEmpty()) {
                    Mod.LOGGER.warn(
                        "[sbw-loader] mod {} provides entrypoint classes but no {}",
                        namespace, MANIFEST_PATH
                    )
                }
                continue
            }

            val info = parseManifest(manifestPath, namespace)
            manifests[namespace] = info

            Mod.LOGGER.info(
                "[sbw-loader] discovered plugin {}: {} item(s), {} gun(s), {} attachment(s), {} vehicle(s), {} projectile(s), {} entrypoint class(es)",
                namespace, info.items.size, info.guns.size, info.attachments.size, info.vehicles.size,
                info.projectiles.size, entrypoints.size
            )
        }
    }

    private fun scanEntrypoints(container: ModContainer, namespace: String): List<String> {
        val annotationDescriptor = TARGET_ANNOTATION.descriptor
        val names = linkedSetOf<String>()

        try {
            for (root in container.rootPaths) {
                Files.walk(root).use { paths ->
                    paths
                        .filter { path ->
                            Files.isRegularFile(path) &&
                                    path.fileName.toString().endsWith(".class")
                        }
                        .forEach { path ->
                            try {
                                val reader = Files.newInputStream(path).use { input ->
                                    ClassReader(input)
                                }

                                var annotated = false

                                reader.accept(
                                    object : ClassVisitor(Opcodes.ASM9) {
                                        override fun visitAnnotation(
                                            descriptor: String,
                                            visible: Boolean
                                        ): AnnotationVisitor? {
                                            if (descriptor == annotationDescriptor) {
                                                annotated = true
                                            }

                                            return null
                                        }
                                    },
                                    ClassReader.SKIP_CODE or
                                            ClassReader.SKIP_DEBUG or
                                            ClassReader.SKIP_FRAMES
                                )

                                if (annotated) {
                                    names.add(reader.className.replace('/', '.'))
                                }
                            } catch (t: Throwable) {
                                Mod.LOGGER.error(
                                    "[sbw-loader] failed to inspect class {} of mod {}",
                                    path, namespace, t
                                )
                            }
                        }
                }
            }
        } catch (t: Throwable) {
            Mod.LOGGER.error(
                "[sbw-loader] failed to scan annotations of mod {}",
                namespace, t
            )
            return emptyList()
        }

        val sortedNames = names.sorted()

        for (name in sortedNames) {
            loadEntrypoint(name, namespace)?.let { instance ->
                loadedEntrypoints
                    .getOrPut(namespace) { mutableListOf() }
                    .add(instance)
            }
        }

        return sortedNames
    }

    private fun loadEntrypoint(className: String, namespace: String): Any? {
        return try {
            val clazz = Class.forName(
                className,
                true,
                TestLoader::class.java.classLoader
            ).kotlin

            val instance = clazz.objectInstance ?: clazz.createInstance()

            Mod.LOGGER.info(
                "[sbw-loader] loaded entrypoint {} (mod={})",
                className, namespace
            )

            instance
        } catch (t: Throwable) {
            // 一个坏插件不应该炸掉整个启动。
            Mod.LOGGER.error(
                "[sbw-loader] failed to load entrypoint {} (mod={}), skipped",
                className, namespace, t
            )
            null
        }
    }

    /**
     * 解析 + 语义校验。校验放在这里是为了「插件写错了就在启动时报错」，
     * 而不是等到注册物品时才发现少了个字段。
     */
    private fun parseManifest(path: Path, namespace: String): LoaderInfo {
        fun fail(message: String): Nothing =
            throw IllegalStateException("[sbw-loader] invalid $MANIFEST_PATH of mod $namespace: $message")

        val text = try {
            Files.readString(path)
        } catch (t: Throwable) {
            fail("cannot be read: $t")
        }

        // 缺字段 / 类型不对 / 语法错误都会以 SerializationException（含 MissingFieldException）抛出。
        val info = try {
            JSON.decodeFromString(LoaderInfo.serializer(), text)
        } catch (t: Exception) {
            fail("cannot be decoded: ${t.message}")
        }

        if (info.formatVersion != FORMAT_VERSION) {
            fail("unsupported FormatVersion=${info.formatVersion} (this build supports $FORMAT_VERSION)")
        }

        val declaredIds = mutableSetOf<String>()
        for ((section, entries) in listOf(
            "Items" to info.items,
            "Guns" to info.guns,
            "Attachments" to info.attachments
        )) {
            for ((id, item) in entries) {
                val entry = "$section['$id']"
                if (!declaredIds.add(id)) {
                    fail("$entry duplicates an item path declared in another section")
                }
                if (':' in id) {
                    fail("$entry must not be namespaced: the namespace is derived from the owning mod")
                }
                if (id.isEmpty() || !ResourceLocation.isValidPath(id)) {
                    fail("$entry is not a valid item path (lowercase a-z, 0-9, '_', '-', '.')")
                }
                if (RARITIES[item.rarity.lowercase()] == null) {
                    fail("$entry.Rarity '${item.rarity}' is unknown (expected one of ${RARITIES.keys.joinToString()})")
                }
                if (item.maxStackSize !in 1..99) {
                    fail("$entry.MaxStackSize=${item.maxStackSize} is out of range 1..99")
                }
                if (item.durability != null && item.durability < 1) {
                    fail("$entry.Durability must be >= 1")
                }
                for (tab in item.itemTabs) {
                    if (':' !in tab || tab.substringBefore(':').isEmpty() || tab.substringAfter(':').isEmpty()
                        || ResourceLocation.tryParse(tab) == null
                    ) {
                        fail("$entry.ItemTabs contains an invalid tab id '$tab' (expected namespace:path)")
                    }
                }
            }
        }

        fun validateEntity(section: String, id: String, width: Float, height: Float) {
            val entry = "$section['$id']"
            if (id.isEmpty() || !ResourceLocation.isValidPath(id)) {
                fail("$entry must be a valid path without a namespace")
            }
            if (!width.isFinite() || width <= 0f) {
                fail("$entry.Width must be finite and greater than 0")
            }
            if (!height.isFinite() || height <= 0f) {
                fail("$entry.Height must be finite and greater than 0")
            }
        }

        for ((id, vehicle) in info.vehicles) {
            validateEntity("Vehicles", id, vehicle.width, vehicle.height)
        }
        for ((id, projectile) in info.projectiles) {
            validateEntity("Projectiles", id, projectile.width, projectile.height)
            if (id in info.vehicles) {
                fail("Projectiles['$id'] duplicates an entity path declared in Vehicles")
            }
        }

        return info
    }

    /** Rarity 已在 [parseManifest] 校验过，这里的 getValue 不会抛。 */
    private fun ItemRegisterInfo.create(itemSupplier: (Item.Properties) -> Item = { Item(it) }): Item {
        val properties = Item.Properties()
            .stacksTo(maxStackSize)
            .rarity(RARITIES.getValue(rarity.lowercase()))
        if (fireResistant) {
            properties.fireResistant()
        }

        durability?.let {
            properties.durability(it)
        }

        return itemSupplier(properties)
    }
}
