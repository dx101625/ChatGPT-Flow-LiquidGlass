package app.chatgpt.flow;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Built-in trilingual dictionary (Simplified Chinese / English / Russian) for MainActivity.
 * Kept as a single self-contained file so community contributors can easily proofread or add translations via PR.
 */
public final class I18n {
    public static final String PREF_KEY = "app_language";
    public static final String LANG_SYSTEM = "system";
    public static final String LANG_ZH = "zh";
    public static final String LANG_EN = "en";
    public static final String LANG_RU = "ru";

    public static final String[] LANGUAGE_OPTIONS = {LANG_SYSTEM, LANG_ZH, LANG_EN, LANG_RU};

    private static final Map<String, String> ZH = new LinkedHashMap<>();
    private static final Map<String, String> EN = new LinkedHashMap<>();
    private static final Map<String, String> RU = new LinkedHashMap<>();

    static {
        // Navigation & App Brand
        put("app_title",
                "ChatGPT 流光 · 液态玻璃",
                "ChatGPT Flow · Liquid Glass",
                "ChatGPT Flow · Liquid Glass");
        put("nav_overview",
                "概览",
                "Overview",
                "Обзор");
        put("nav_appearance",
                "外观",
                "Appearance",
                "Оформление");
        put("nav_about",
                "关于",
                "About",
                "О модуле");
        put("nav_current_suffix",
                "，当前页面",
                ", current tab",
                ", текущая вкладка");

        // Overview Header & Interactive Sandbox
        put("overview_title",
                "流光背景",
                "Flow Backdrop",
                "Плавный фон");
        put("slogan",
                "让每一次对话，都有自己的色彩。",
                "Give every conversation its own color and depth.",
                "Подарите каждому диалогу свой цвет и глубину.");
        put("sandbox_cd",
                "交互式液态玻璃预览沙盒",
                "Interactive Liquid Glass preview sandbox",
                "Интерактивное превью Liquid Glass");
        put("sandbox_ai_rim_cd",
                "体验 AI 思考呼吸光边",
                "Preview AI thinking breathing rim",
                "Проверить свечение поля ввода при ответе ИИ");
        put("sandbox_preview_light",
                "浅色预览",
                "Light",
                "Светлая");
        put("sandbox_preview_dark",
                "深色预览",
                "Dark",
                "Тёмная");
        put("sandbox_preview_toggle_cd",
                "切换沙盒深浅模式预览",
                "Toggle sandbox light/dark preview",
                "Переключить светлую или тёмную тему превью");
        put("sandbox_prompt",
                "询问 ChatGPT",
                "Ask ChatGPT",
                "Спросите ChatGPT");
        put("sandbox_tip",
                "上下拖动体验折射 · 点输入框试能量光标/粒子 · 点声波试呼吸光边",
                "Drag vertically for refraction · Tap input for cursor/particles · Tap wave for AI rim",
                "Потяните вверх/вниз для преломления · Нажмите на ввод или волну для эффектов");
        put("sandbox_user_msg",
                "用液态玻璃写一段代码",
                "Write code in Liquid Glass",
                "Напиши код в Liquid Glass");
        put("sandbox_user_msg_new_year",
                "%d 新年快乐，写段液态玻璃",
                "Happy %d · Liquid Glass",
                "%d · Код в Liquid Glass");
        put("sandbox_copy_code",
                "kotlin  ·  复制代码",
                "kotlin  ·  Copy code",
                "kotlin  ·  Копировать");
        put("wallpaper_preview_hint",
                "壁纸与遮罩清晰度实时预览",
                "Live wallpaper blur & readability veil preview",
                "Предпросмотр размытия и вуали обоев");

        // Overview Master Switch & Restart
        put("master_title",
                "启用流光背景",
                "Enable Flow Backdrop",
                "Включить фон Flow");
        put("master_sub_default",
                "关闭后使用原生纯白／深色背景，液态玻璃仍独立生效",
                "Uses native light/dark background when off; Liquid Glass stays independent",
                "Без фона используется стандартный фон; Liquid Glass работает независимо");
        put("master_sub_on",
                "流光背景已开启 · 后台自动暂停",
                "Flow active · Pauses automatically in background",
                "Фон включён · Автопауза в фоне");
        put("master_sub_off",
                "流光已关闭 · 液态玻璃仍独立生效",
                "Flow off · Liquid Glass remains active",
                "Фон выключен · Liquid Glass активен");
        put("restart_btn",
                "重启 ChatGPT",
                "Restart ChatGPT",
                "Перезапустить ChatGPT");
        put("restart_btn_busy",
                "正在重启 ChatGPT…",
                "Restarting ChatGPT…",
                "Перезапуск ChatGPT…");
        put("restart_hint",
                "有 Root 时自动强行停止并重开；无 Root 时自动跳转系统应用详情页辅助停止。",
                "Force-stops and relaunches with Root; opens App Info when non-Root.",
                "С Root перезапускает автоматически; без Root открывает экран «О приложении».");

        // Diagnostics & Quick Stats
        put("diag_section",
                "运行诊断",
                "Runtime Diagnostics",
                "Диагностика");
        put("diag_section_sub",
                "智能版本校验与自动兼容",
                "Smart build verification & auto-compat",
                "Проверка версии и автосовместимость");
        put("diag_hook_label",
                "注入状态",
                "Hook Status",
                "Статус модуля");
        put("diag_version_label",
                "版本兼容",
                "Compatibility",
                "Совместимость");
        put("diag_checking",
                "检测中…",
                "Checking…",
                "Проверка…");
        put("diag_not_installed",
                "未安装 ChatGPT",
                "ChatGPT not installed",
                "ChatGPT не установлен");
        put("diag_wait_install",
                "等待安装目标应用",
                "Waiting for target app",
                "Ожидание установки ChatGPT");
        put("diag_ver_exact",
                "%s (%d) · 已验证完整适配",
                "%s (%d) · Fully verified",
                "%s (%d) · Полная поддержка");
        put("diag_ver_iso",
                "%s (%d) · 符号一致自动放行",
                "%s (%d) · Isomorphic match",
                "%s (%d) · Совместимо (сигнатуры совпали)");
        put("diag_ver_auto",
                "%s (%d) · 自动兼容兜底",
                "%s (%d) · Auto-compat fallback",
                "%s (%d) · Автосовместимость");
        put("diag_ver_unlisted",
                "%s (%d) · 未收录（将自动兼容）",
                "%s (%d) · Unlisted (auto-compat)",
                "%s (%d) · Новая версия (автосовместимость)");
        put("diag_hook_auto",
                "已激活 · 自动兼容模式（待完整适配）",
                "Active · Auto-compat mode",
                "Активен · Режим автосовместимости");
        put("diag_hook_iso",
                "已激活 · 复用 %d 映射",
                "Active · Reusing %d symbols",
                "Активен · Карта символов %d");
        put("diag_hook_exact",
                "已激活 · 握手正常",
                "Active · Handshake OK",
                "Активен · Подключён");
        put("diag_hook_wait",
                "待连接（重启 ChatGPT 后刷新）",
                "Pending (restart ChatGPT to refresh)",
                "Ожидание (перезапустите ChatGPT)");
        put("diag_copy_title",
                "复制脱敏诊断信息",
                "Copy Diagnostics",
                "Копировать диагностику");
        put("diag_copy_sub",
                "用于提交 Issue 排障，不含任何聊天或账号隐私",
                "Sanitized info for bug reports — no chats or account data",
                "Технические данные для отчётов — без чатов и аккаунта");
        put("toast_diag_copied",
                "已复制脱敏诊断信息到剪贴板",
                "Diagnostics copied to clipboard",
                "Диагностика скопирована в буфер обмена");

        put("stats_section",
                "当前配置速览",
                "Current Setup",
                "Текущие настройки");
        put("stats_section_sub",
                "点击直达调节",
                "Tap to customize",
                "Нажмите для настройки");
        put("stat_bg_style",
                "背景风格",
                "Backdrop",
                "Фон");
        put("stat_bg_wallpaper",
                "静态壁纸",
                "Wallpaper",
                "Обои");
        put("stat_bg_dual_wallpaper",
                "双模壁纸",
                "Dual Wall",
                "2 обоев");
        put("stat_bg_wallpaper_empty",
                "待选壁纸",
                "Pick photo",
                "Выбрать");
        put("stat_bg_material_you",
                "动态取色",
                "Material You",
                "Material You");
        put("stat_transparency",
                "面板透明",
                "Clarity",
                "Прозрачн.");
        put("stat_dispersion",
                "彩虹色散",
                "Dispersion",
                "Дисперсия");

        // Appearance Sub-tabs & Background Tab
        put("appearance_title",
                "外观",
                "Appearance",
                "Оформление");
        put("appearance_subtitle",
                "背景风格、液态玻璃光学与高级偏好。",
                "Backdrop style, Liquid Glass optics, and advanced preferences.",
                "Стиль фона, оптика Liquid Glass и дополнительные параметры.");
        put("tab_background",
                "背景",
                "Backdrop",
                "Фон");
        put("tab_glass",
                "玻璃",
                "Glass",
                "Стекло");
        put("tab_advanced",
                "高级",
                "Advanced",
                "Прочее");
        put("bg_mode_section",
                "背景模式",
                "Backdrop Mode",
                "Режим фона");
        put("mode_flow",
                "精选流光",
                "Flow",
                "Градиент");
        put("mode_material_you",
                "Material You",
                "Material You",
                "Material You");
        put("mode_wallpaper",
                "自定义壁纸",
                "Wallpaper",
                "Обои");
        put("flow_palette_section",
                "流光配色方案（深浅双主题自适应）",
                "Flow Palettes (Light & Dark Adaptive)",
                "Палитры Flow (светлая и тёмная темы)");

        // 6 Curated Flow Theme Names
        put("theme_aurora",
                "极光蓝粉",
                "Aurora",
                "Сияние");
        put("theme_sunset",
                "落日橘粉",
                "Sunset",
                "Закат");
        put("theme_glacier",
                "冰川青蓝",
                "Glacier",
                "Ледник");
        put("theme_sakura",
                "樱花粉紫",
                "Sakura",
                "Сакура");
        put("theme_mint",
                "薄荷森氧",
                "Mint",
                "Мята");
        put("theme_nebula",
                "暗夜星云",
                "Nebula",
                "Туманность");

        put("flow_motion_section",
                "动态流光调节",
                "Flow Motion",
                "Настройки анимации");
        put("slider_speed",
                "流动速度",
                "Flow Speed",
                "Скорость потока");
        put("slider_speed_desc",
                "调节流光移动节奏，数值越大变化越快。",
                "Controls ambient drift pace; higher values animate faster.",
                "Скорость переливов градиента; чем выше, тем быстрее.");
        put("slider_strength",
                "色彩强度",
                "Color Strength",
                "Насыщенность");
        put("slider_strength_desc",
                "设为 0% 可呈现极简原生纯色背景 + 液态玻璃。",
                "Set to 0% for a clean solid native background with Liquid Glass.",
                "При 0% остаётся чистый однотонный фон и эффект Liquid Glass.");

        // Material You
        put("my_section",
                "系统动态取色",
                "Dynamic System Colors",
                "Динамические цвета системы");
        put("my_title",
                "Android 12+ 动态色板",
                "Android 12+ Monet Palette",
                "Палитра Monet (Android 12+)");
        put("my_desc_ok",
                "已同步系统壁纸主色，深浅色自动保底文字对比度",
                "Synced with system wallpaper tones with guaranteed text contrast",
                "Синхронизировано с обоями системы; контраст текста защищён");
        put("my_desc_fallback",
                "当前系统不支持动态取色，自动回退极光蓝粉",
                "Dynamic colors unavailable on this ROM; falling back to Aurora",
                "Не поддерживается системой; используется палитра «Сияние»");

        // Custom Static Wallpaper
        put("wall_section",
                "静态壁纸设置（0fps 零耗电）",
                "Static Wallpaper (0fps, Zero Battery)",
                "Статические обои (0fps, без расхода батареи)");
        put("wall_slot_light",
                "浅色壁纸",
                "Light Mode",
                "Светлая тема");
        put("wall_slot_dark",
                "深色壁纸",
                "Dark Mode",
                "Тёмная тема");
        put("wall_title_on",
                "独立壁纸已启用",
                "Dedicated Wallpaper Active",
                "Отдельные обои включены");
        put("wall_title_reusing",
                "自动复用另一模式壁纸",
                "Reusing Other Mode Wallpaper",
                "Обои из другой темы");
        put("wall_title_off",
                "纯静态自定义壁纸",
                "Static Custom Wallpaper",
                "Статические пользовательские обои");
        put("wall_desc_on",
                "零存储权限 · 自动暂停流光动画，所有玻璃实时折射此图",
                "No storage permission · Pauses flow animation while glass refracts this image",
                "Без прав на память · Анимация на паузе, стекло преломляет эти обои");
        put("wall_desc_reusing",
                "未单独指定时自动复用已选壁纸，点击下方可配专属日夜双壁纸",
                "Reuses your configured photo; pick one below for separate light/dark wallpapers",
                "Используется выбранное фото; задайте отдельное ниже для дня и ночи");
        put("wall_desc_off",
                "无需存储权限，点击下方从系统相册挑选图片",
                "No storage permission needed; tap below to pick a photo",
                "Права на память не нужны — выберите фото из галереи ниже");
        put("wall_btn_pick",
                "选择壁纸图片",
                "Choose Image",
                "Выбрать обои");
        put("wall_btn_replace",
                "更换壁纸",
                "Change",
                "Заменить");
        put("wall_btn_clear",
                "清除此壁纸",
                "Clear",
                "Удалить");
        put("wall_blur",
                "壁纸柔焦模糊",
                "Wallpaper Soft Blur",
                "Мягкое размытие обоев");
        put("wall_blur_desc",
                "松手后一次性后台预模糊缓存，绘制期零高斯模糊开销。",
                "Pre-blurred once in background on release; zero per-frame blur cost.",
                "Размывается один раз в фоне и кэшируется; 0 нагрузки при отрисовке.");
        put("wall_veil",
                "阅读遮罩浓度",
                "Readability Veil",
                "Затемнение для читаемости");
        put("wall_veil_desc",
                "浅色叠加柔白纱、深色自动柔和加重黑纱，保护暗黑文字清晰度。",
                "Adds a soft light or dark veil to keep chat text crisp and legible.",
                "Накладывает мягкую светлую или тёмную вуаль, сохраняя чёткость текста.");

        // Glass Tab
        put("preset_section",
                "一键光学预设",
                "Optical Presets",
                "Оптические пресеты");
        put("preset_apple",
                "苹果标准",
                "Apple Standard",
                "Стандарт Apple");
        put("preset_apple_sub",
                "96% 透明 · 标准棱镜",
                "96% clear · Balanced prism",
                "96% прозр. · Баланс");
        put("preset_crystal",
                "纯净无色散",
                "Pure Crystal",
                "Чистый кристалл");
        put("preset_crystal_sub",
                "98% 透明 · 0% 彩虹边",
                "98% clear · 0% rainbow",
                "98% прозр. · Без радуги");
        put("preset_prism",
                "高折光棱镜",
                "High Prism",
                "Яркая призма");
        put("preset_prism_sub",
                "强凸透镜 · 绚丽色散",
                "Strong lens · Vivid prism",
                "Сильная линза · Радуга");
        put("preset_mist",
                "微透柔光",
                "Soft Mist",
                "Мягкая дымка");
        put("preset_mist_sub",
                "72% 透明 · 柔和衬字",
                "72% clear · Soft backing",
                "72% прозр. · Мягкий фон");
        put("toast_preset_applied",
                "已应用「%s」预设",
                "Applied \"%s\" preset",
                "Применён пресет «%s»");

        put("chat_fx_section",
                "对话区玻璃与输入动效",
                "Chat Glass & Input Effects",
                "Стекло чата и эффекты ввода");
        put("fx_bubble_title",
                "用户消息气泡液态玻璃",
                "User Message Bubble Glass",
                "Liquid Glass для пузырей сообщений");
        put("fx_bubble_desc",
                "纯背景液态玻璃，保留原色气泡质感且 120Hz 滑动流畅",
                "Pure-backdrop glass keeping native bubble tint at smooth 120Hz scrolling",
                "Чистое стекло с сохранением оттенка пузырей и плавностью 120 Гц");
        put("fx_code_title",
                "Markdown 代码块液态玻璃",
                "Markdown Code Block Glass",
                "Liquid Glass для блоков кода");
        put("fx_code_desc",
                "柔和通透玻璃容器，兼顾流光/壁纸透感与代码语法清晰度",
                "Clear glass code cards balancing backdrop glow with syntax readability",
                "Полупрозрачные карточки кода с сохранением читаемости синтаксиса");
        put("fx_ai_rim_title",
                "AI 生成时输入框呼吸光边",
                "AI Thinking Breathing Rim",
                "Дышащая подсветка при ответе ИИ");
        put("fx_ai_rim_desc",
                "仅在思考或流式回复时泛起彩光呼吸边，结束后回归 0fps",
                "Soft iridescent rim while AI thinks or streams; returns to 0fps when idle",
                "Мягкое сияние рамки во время генерации ответа; 0fps в покое");
        put("fx_typing_title",
                "输入框能量动效",
                "Composer Energy Effects",
                "Эффекты ввода текста");
        put("fx_typing_desc",
                "果冻文字、删除粒子与清透亮蓝能量光标，静止后自动归 0fps",
                "Jelly text, delete burst particles, and energy cursor; 0fps when idle",
                "Желейный текст, частицы удаления и неоновый курсор; 0fps в покое");

        put("optics_section",
                "核心光学微调",
                "Core Optical Tuning",
                "Тонкая настройка оптики");
        put("optics_opacity",
                "面板与输入框透明度",
                "Panel & Input Transparency",
                "Прозрачность панелей и ввода");
        put("optics_opacity_desc",
                "90% 起输入框完全零雾化，清透呈现底层画面。",
                "90%+ renders a crystal-clear composer with zero milky haze.",
                "От 90% поле ввода становится кристально прозрачным без дымки.");
        put("optics_refraction",
                "全局边缘折射强度",
                "Edge Refraction Strength",
                "Сила преломления краёв");
        put("optics_refraction_desc",
                "控制输入框、按钮、底栏与弹窗边缘凸透镜弯曲幅度。",
                "Controls convex lens bending along bars, buttons, and popups.",
                "Регулирует изгиб линзы по краям кнопок, панелей и меню.");
        put("optics_dispersion",
                "彩虹光谱色散强度",
                "Chromatic Dispersion",
                "Хроматическая дисперсия");
        put("optics_dispersion_desc",
                "七波段棱镜色散；设为 0% 获得纯净无彩虹水晶。",
                "7-band prism dispersion; set to 0% for colorless crystal glass.",
                "7-спектральная призма; при 0% стекло становится бесцветным.");

        put("glass_off_section",
                "液态玻璃状态",
                "Liquid Glass Status",
                "Статус Liquid Glass");
        put("glass_off_title",
                "启用液态玻璃引擎",
                "Enable Liquid Glass Engine",
                "Включить движок Liquid Glass");
        put("glass_off_desc",
                "当前已关闭；开启后即可使用实时折射、光学预设与对话区玻璃",
                "Currently disabled; enable for live refraction, presets, and chat glass",
                "Сейчас выключен; включите для преломления, пресетов и стекла чата");

        put("legacy_section",
                "Android 12L 磨砂兼容",
                "Android 12L Frosted Fallback",
                "Матовое стекло (Android 12L)");
        put("legacy_frost",
                "高斯磨砂材质",
                "Frosted Blur Material",
                "Гауссово размытие");
        put("legacy_frost_desc",
                "为控件、侧栏与弹窗提供磨砂模糊效果",
                "Applies frosted blur to controls, drawers, and popups",
                "Добавляет матовое размытие для элементов, меню и боковой панели");
        put("legacy_blur",
                "磨砂模糊半径",
                "Blur Radius",
                "Радиус размытия");
        put("legacy_tint",
                "磨砂底色浓度",
                "Surface Tint",
                "Плотность оттенка");

        // Advanced Tab
        put("adv_perf_section",
                "性能与总开关",
                "Performance & Master Switches",
                "Производительность и переключатели");
        put("adv_power_title",
                "动态节能模式",
                "Dynamic Power Saver",
                "Динамическое энергосбережение");
        put("adv_power_desc",
                "静止 0fps 休眠、GPU 静态缓存与按需刷新；关闭则保持流光持续流动",
                "0fps idle sleep, GPU caching, and on-demand redraws; turn off for continuous flow",
                "Сон 0fps в покое и GPU-кэш; выключите для непрерывной анимации");
        put("adv_liquid_title",
                "液态玻璃总开关",
                "Liquid Glass Master Switch",
                "Главный переключатель Liquid Glass");
        put("adv_liquid_desc",
                "关闭后仅保留背景效果，按钮与输入框恢复 ChatGPT 原生材质",
                "Keeps backdrop only and restores native ChatGPT surfaces when off",
                "При выключении остаётся только фон, а кнопки становятся стандартными");

        put("adv_lang_section",
                "界面语言",
                "Language",
                "Язык интерфейса");
        put("adv_lang_title",
                "应用语言",
                "App Language",
                "Язык приложения");
        put("adv_lang_desc",
                "切换模块设置页语言（支持中 / 英 / 俄）",
                "Choose module UI language (Chinese / English / Russian)",
                "Выберите язык настроек модуля (中文 / English / Русский)");
        put("lang_system",
                "跟随系统",
                "Follow system",
                "Как в системе");
        put("lang_dialog_title",
                "选择应用语言",
                "Choose Language",
                "Выбор языка");

        put("adv_backup_section",
                "配置管理",
                "Configuration Backup",
                "Управление настройками");
        put("btn_export",
                "导出配置",
                "Export",
                "Экспорт");
        put("btn_import",
                "导入配置",
                "Import",
                "Импорт");
        put("btn_reset",
                "恢复默认设置",
                "Reset to Defaults",
                "Сбросить настройки");
        put("backup_hint",
                "通过系统剪贴板导出/导入 JSON 参数，无需任何存储权限。",
                "Exports/imports JSON via clipboard with no storage permissions required.",
                "Экспорт и импорт JSON через буфер обмена без прав на память.");
        put("reset_dialog_msg",
                "将主题、光学参数及全部开关重置为出厂推荐值，并清除已导入的自定义壁纸。",
                "Resets themes, optical sliders, and switches to recommended defaults and clears any custom wallpaper.",
                "Сбросит темы, оптику и переключатели к значениям по умолчанию и удалит обои.");
        put("btn_cancel",
                "取消",
                "Cancel",
                "Отмена");
        put("btn_confirm_reset",
                "恢复默认",
                "Reset",
                "Сбросить");
        put("btn_got_it",
                "我知道了",
                "Got it",
                "Понятно");

        // About Page & Usage Help
        put("about_ver_line",
                "版本 %s",
                "Version %s",
                "Версия %s");
        put("about_section_module",
                "关于模块",
                "About Module",
                "О модуле");
        put("about_intro",
                "为 Android 版 ChatGPT 带来 4D Apple 风格 AGSL 液态玻璃（含气泡与代码块）、6 套精选流光与浅深双壁纸、AI 呼吸光边及输入框能量动效，支持静止 0fps 与交互 120Hz 按需调度。",
                "Brings 4D Apple-style AGSL Liquid Glass (including bubbles & code blocks), curated flow palettes, dual light/dark wallpapers, an AI thinking rim, and typing effects to ChatGPT, with 0fps idle and on-demand 120Hz motion.",
                "Добавляет в ChatGPT 4D AGSL Liquid Glass (включая пузыри и блоки кода), коллекции градиентов, двойные светлые/тёмные обои, свечение при ответе ИИ и анимации ввода с 0 fps в простое и 120 Гц при взаимодействии.");
        put("about_section_help",
                "帮助与反馈",
                "Help & Feedback",
                "Помощь и обратная связь");
        put("about_usage_title",
                "使用帮助",
                "Usage Guide",
                "Инструкция");
        put("about_usage_sub",
                "三步上手、作用域设置与重启说明",
                "3-step setup, scope configuration, and restart tips",
                "Настройка за 3 шага, область действия и перезапуск");
        put("about_feedback_title",
                "反馈问题与适配",
                "Issues & Adaptation",
                "Баги и поддержка версий");
        put("about_feedback_sub",
                "提交 Bug 报告、翻译校对或新版 ChatGPT 适配请求",
                "Report bugs, help with translations, or request new ChatGPT builds",
                "Сообщить об ошибке, помочь с переводом или запросить адаптацию");
        put("about_section_ver",
                "版本信息",
                "Build Information",
                "Сведения о сборке");
        put("about_info_chatgpt",
                "适配 ChatGPT",
                "Target ChatGPT",
                "Версии ChatGPT");
        put("about_info_builds",
                "构建版本",
                "Verified Builds",
                "Сборки (versionCode)");
        put("about_info_builds_val",
                "2630709 – 2636300（含自动兼容）",
                "2630709 – 2636300 (+ auto-compat)",
                "2630709 – 2636300 (+ автосовм.)");
        put("about_info_api",
                "框架接口",
                "Xposed API",
                "Интерфейс Xposed");

        put("help_step1_title",
                "启用模块",
                "Enable Module",
                "Включите модуль");
        put("help_step1_desc",
                "在 LSPosed 管理器中启用「ChatGPT 流光 · 液态玻璃」",
                "Enable \"ChatGPT Flow · Liquid Glass\" in LSPosed Manager",
                "Включите «ChatGPT Flow · Liquid Glass» в LSPosed Manager");
        put("help_step2_title",
                "勾选作用域",
                "Select Scope",
                "Выберите область");
        put("help_step2_desc",
                "在作用域列表中仅需勾选「ChatGPT」",
                "Check only \"ChatGPT\" in the module scope list",
                "Отметьте в списке приложений только «ChatGPT»");
        put("help_step3_title",
                "重启应用生效",
                "Restart to Apply",
                "Перезапустите ChatGPT");
        put("help_step3_desc",
                "回到「概览」点击「重启 ChatGPT」，有 Root 自动强停重开，无 Root 跳转应用详情页辅助停止",
                "Return to Overview and tap \"Restart ChatGPT\" (auto with Root, or App Info without Root)",
                "Откройте «Обзор» и нажмите «Перезапустить ChatGPT» (авто с Root или через «О приложении»)");

        // Toasts
        put("toast_reset_done",
                "已恢复出厂推荐配置",
                "Restored default settings",
                "Настройки по умолчанию восстановлены");
        put("toast_no_gallery",
                "未找到可用的系统图库选择器",
                "No system image picker found",
                "Системный выбор изображений не найден");
        put("toast_wall_cleared",
                "已清除自定义壁纸",
                "Custom wallpaper cleared",
                "Пользовательские обои удалены");
        put("toast_wall_processing",
                "正在处理壁纸…",
                "Processing wallpaper…",
                "Обработка обоев…");
        put("toast_wall_failed",
                "读取所选图片失败，请换一张图片重试",
                "Failed to decode selected image; please try another photo",
                "Не удалось прочитать изображение; попробуйте другое фото");
        put("toast_wall_applied",
                "壁纸已应用（静态 0fps 模式）",
                "Wallpaper applied (static 0fps mode)",
                "Обои применены (статический режим 0fps)");
        put("toast_clip_unavailable",
                "无法访问系统剪贴板",
                "System clipboard unavailable",
                "Буфер обмена недоступен");
        put("toast_clip_exported",
                "已将当前 JSON 配置复制到剪贴板",
                "Current JSON config copied to clipboard",
                "Конфигурация JSON скопирована в буфер обмена");
        put("toast_clip_empty",
                "剪贴板为空，请先复制配置 JSON",
                "Clipboard is empty; copy a config JSON first",
                "Буфер обмена пуст; сначала скопируйте JSON");
        put("toast_clip_invalid",
                "剪贴板内容不是有效的模块配置 JSON",
                "Clipboard content is not a valid module config JSON",
                "Содержимое буфера не является корректным JSON модуля");
        put("toast_clip_imported",
                "已从剪贴板导入并应用配置",
                "Configuration imported and applied",
                "Конфигурация импортирована и применена");
        put("toast_chatgpt_missing",
                "未在当前 Android 用户中找到 ChatGPT",
                "ChatGPT not found for the current Android user",
                "ChatGPT не найден у текущего пользователя Android");
        put("toast_relaunch_failed",
                "已停止 ChatGPT，系统未能重新打开它",
                "ChatGPT stopped, but the system could not relaunch it",
                "ChatGPT остановлен, но системе не удалось открыть его снова");
        put("toast_no_root",
                "未获 Root 授权，已打开应用详情页，请点击「强行停止」后重开 ChatGPT",
                "Root denied; App Info opened — tap Force Stop, then reopen ChatGPT",
                "Нет прав Root; открыто «О приложении» — нажмите «Остановить» и откройте ChatGPT");
        put("toast_stop_failed",
                "Root 已授权，系统未能强行停止 ChatGPT",
                "Root granted, but force-stop failed",
                "Права Root получены, но не удалось остановить ChatGPT");
        put("toast_stop_timeout",
                "等待 Root 授权或停止 ChatGPT 超时",
                "Timed out waiting for Root or stopping ChatGPT",
                "Истекло время ожидания Root или остановки ChatGPT");
        put("toast_restart_interrupted",
                "重启 ChatGPT 已中断",
                "ChatGPT restart interrupted",
                "Перезапуск ChatGPT прерван");
        put("toast_no_browser",
                "未找到可用的浏览器打开链接",
                "No browser available to open the link",
                "Не найден браузер для открытия ссылки");

        // New Year Easter Egg
        put("egg_tap_more",
                "再轻点 %d 次解锁新年彩蛋 ✨",
                "Tap %d more times for a New Year surprise ✨",
                "Нажмите ещё %d раза для новогоднего сюрприза ✨");
        put("egg_title",
                "%d 新年快乐",
                "Happy New Year %d",
                "С Новым %d годом");
        put("egg_wish_body",
                "愿每一束流光，都映照清晰的灵感与热爱。\n感谢一路同行，祝你新岁万事顺遂！",
                "May every flow of light reflect clarity, wonder, and inspiration.\nThank you for being part of the journey!",
                "Пусть каждый поток света дарит ясность и вдохновение.\nСпасибо, что вы с нами — счастливого Нового года!");
        put("egg_tap_sky",
                "轻点上方流光夜空，可继续绽放烟花",
                "Tap the night sky above to launch more fireworks",
                "Нажмите на ночное небо выше, чтобы запустить салют");
        put("egg_btn_close",
                "收下祝福",
                "Cheers!",
                "Спасибо!");
    }

    private I18n() {}

    private static void put(String key, String zh, String en, String ru) {
        ZH.put(key, zh);
        EN.put(key, en);
        RU.put(key, ru);
    }

    public static String normalizePreference(String raw) {
        if (LANG_ZH.equals(raw) || LANG_EN.equals(raw) || LANG_RU.equals(raw)) return raw;
        return LANG_SYSTEM;
    }

    public static String resolve(String prefValue, Locale systemLocale) {
        String pref = normalizePreference(prefValue);
        if (!LANG_SYSTEM.equals(pref)) return pref;
        String code = systemLocale == null ? "" : systemLocale.getLanguage();
        if ("zh".equalsIgnoreCase(code)) return LANG_ZH;
        if ("ru".equalsIgnoreCase(code)) return LANG_RU;
        return LANG_EN;
    }

    public static String tr(String lang, String key) {
        Map<String, String> table = tableFor(lang);
        String value = table.get(key);
        if (value != null) return value;
        String fallback = EN.get(key);
        return fallback != null ? fallback : key;
    }

    public static String fmt(String lang, String key, Object... args) {
        return String.format(Locale.ROOT, tr(lang, key), args);
    }

    public static String themeName(String lang, String themeId) {
        return tr(lang, "theme_" + Palette.normalizeTheme(themeId));
    }

    public static String languageOptionLabel(String activeLang, String optionCode) {
        if (LANG_ZH.equals(optionCode)) return "简体中文";
        if (LANG_EN.equals(optionCode)) return "English";
        if (LANG_RU.equals(optionCode)) return "Русский";
        return tr(activeLang, "lang_system");
    }

    public static boolean isNewYearWindow(int monthOneBased, int dayOfMonth) {
        return monthOneBased == 1 && dayOfMonth >= 1 && dayOfMonth <= 7;
    }

    public static String[] typingDemoFrames(String lang) {
        if (LANG_ZH.equals(lang)) {
            return new String[]{"", "液", "液态", "液态玻", "液态玻璃", "液态玻", "液态"};
        }
        if (LANG_RU.equals(lang)) {
            return new String[]{"", "Жи", "Жид", "Жидкое", "Жидкое стекло", "Жидкое", "Жид"};
        }
        return new String[]{"", "Li", "Liq", "Liquid", "Liquid Glass", "Liquid", "Liq"};
    }

    static Map<String, String> zhTable() {
        return Collections.unmodifiableMap(ZH);
    }

    static Map<String, String> enTable() {
        return Collections.unmodifiableMap(EN);
    }

    static Map<String, String> ruTable() {
        return Collections.unmodifiableMap(RU);
    }

    private static Map<String, String> tableFor(String lang) {
        if (LANG_ZH.equals(lang)) return ZH;
        if (LANG_RU.equals(lang)) return RU;
        return EN;
    }
}
