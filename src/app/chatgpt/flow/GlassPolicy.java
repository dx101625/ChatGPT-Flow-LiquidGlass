package app.chatgpt.flow;

/** Targets ChatGPT chrome, floating controls, search bars, pills, sheets, menus, and dialogs. */
public final class GlassPolicy {
    public static final int NONE = 0, BUTTON = 1, SWITCH = 2, INPUT = 3, VOICE = 4,
            MENU = 5, EXCLUDE = 6, SELECTED_TAB = 7, PLAIN_BUTTON = 8,
            COMPOSER_MENU = 9, MODE_TRACK = 10, PILL = 11, SETTINGS_CARD = 12,
            TAB_BAR = 13, USER_BUBBLE = 14, CODE_BLOCK = 15;

    static final boolean DEFAULT_FROSTED = true;
    static final int DEFAULT_BLUR_DP = 22;
    static final int DEFAULT_TINT = 38;

    private GlassPolicy() {}

    // WindowManager.LayoutParams.TYPE_APPLICATION_ABOVE_SUB_PANEL is hidden in the public SDK.
    private static final int TYPE_APPLICATION_ABOVE_SUB_PANEL = 1005;

    /** LocalFloatingToolbarPopup tags its inner panel. RemoteFloatingToolbarPopup has no tag. */
    public static boolean isSelectionToolbar(boolean tagged, int windowType, boolean clippingEnabled) {
        return tagged || (windowType == TYPE_APPLICATION_ABOVE_SUB_PANEL && !clippingEnabled);
    }

    public static int kind(String tag) {
        if (tag == null) return NONE;
        if (tag.equals("FlowModeSelectionIndicator")) return SELECTED_TAB;
        if (composerButton(tag)) return PLAIN_BUTTON;
        if (tag.contains("Scrim") || tag.contains("CursorHandle") || tag.contains("SelectionHandle")) return EXCLUDE;
        if (pillTag(tag)) return PILL;
        if (menuTag(tag)) return MENU;
        if (tag.equals("ComposerVoiceButton") || tag.equals("ConversationTopBarVoiceButton")) return VOICE;
        if (tag.equals("SegmentedPillTabRow") || tag.equals("PillTabRow")) return MODE_TRACK;
        if (tag.equals("WorkModeToggle") || tag.equals("TopBarPill") || tag.equals("PillSelector")) return SWITCH;
        if (inputTag(tag)) return INPUT;
        if (buttonTag(tag)) return BUTTON;
        if (cardTag(tag)) return SETTINGS_CARD;
        if (codeBlockTag(tag)) return CODE_BLOCK;
        if (bubbleTag(tag)) return USER_BUBBLE;
        return NONE;
    }

    public static int combine(int current, int parent) {
        if (current == EXCLUDE || parent == EXCLUDE) return EXCLUDE;
        if (current == PLAIN_BUTTON || parent == PLAIN_BUTTON) return PLAIN_BUTTON;
        if (current == SELECTED_TAB || parent == SELECTED_TAB) return SELECTED_TAB;
        if (current == PILL || parent == PILL) return PILL;
        if (current == MENU || parent == MENU) return MENU;
        if (current == VOICE || parent == VOICE) return VOICE;
        if (current == MODE_TRACK || parent == MODE_TRACK) return MODE_TRACK;
        if (current == SWITCH || parent == SWITCH) return SWITCH;
        if (current == BUTTON || parent == BUTTON) return BUTTON;
        if (current == SETTINGS_CARD || parent == SETTINGS_CARD) return SETTINGS_CARD;
        if (current == CODE_BLOCK || parent == CODE_BLOCK) return CODE_BLOCK;
        if (current == USER_BUBBLE || parent == USER_BUBBLE) return USER_BUBBLE;
        return current != NONE ? current : parent;
    }

    public static boolean inputTag(String tag) {
        return tag.equals("MultilineComposerLayout") || tag.equals("MultilineComposerLayoutContent")
                || tag.equals("MultilineComposerLayoutContentImpl") || tag.equals("ComposerInputHost")
                || tag.equals("ComposerInputHostContent") || tag.equals("ComposerLayout")
                || tag.equals("ConversationComposer") || tag.equals("ChatComposer")
                || tag.equals("MainComposer") || tag.equals("WorkComposer") || tag.equals("CalpicoComposer")
                || tag.equals("ComposerInputPanel") || tag.equals("ComposerInputPanelHost")
                || tag.equals("ImagesComposerPanel")
                || tag.equals("VoiceNoteComposerPanel") || tag.equals("VoiceNoteComposerPanelImpl")
                || tag.equals("WritingBlockFollowUpComposer") || tag.equals("WritingBlockMagicEditComposer")
                || tag.equals("ThemePreviewComposer")
                || tag.equals("BrowserInput")
                || tag.equals("ComposerTextField") || tag.equals("MultilineComposerTextField")
                || tag.equals("SimpleTextField") || tag.equals("SimpleTextFieldLayout")
                || tag.equals("MultilineComposerTextFieldContent") || tag.equals("MultilineComposerTextFieldContentImpl");
    }

    public static boolean pillTag(String tag) {
        return tag.equals("ConversationSearchBar") || tag.equals("ConversationSearchPill")
                || tag.equals("SettingsSearchBar") || tag.equals("BottomSearchBar")
                || tag.equals("BottomSearchBarLayout") || tag.equals("DirectorySearchEntry")
                || tag.equals("SearchBarRow") || tag.equals("SearchPillLayout")
                || tag.equals("PluginsDirectorySearchEntry") || tag.equals("ScheduledAutomationsSearchBar")
                || tag.equals("SearchBar") || tag.equals("SimpleSearchBar")
                || tag.equals("SuggestionPill") || tag.equals("BusinessProfileStarterPill")
                || tag.equals("TaskPill") || tag.equals("AutomationTaskPill") || tag.equals("AutomationTaskPillImpl")
                || tag.equals("ConversationComposerPill") || tag.equals("ConversationImageActionPill")
                || tag.equals("ConversationTopBarPill") || tag.equals("ConversationTopBarUpgradePill")
                || tag.equals("CodexRemoteTopBarThreadPill") || tag.equals("CodexRemoteTopBarThreadPillContent")
                || tag.equals("CodexRemoteHostChip")
                || tag.equals("ViewModePill") || tag.equals("TppNuxModePill")
                || tag.equals("ComposerChip") || tag.equals("ComposerChipImpl") || tag.equals("ComposerContextChip")
                || tag.equals("ComposerAttachmentCard") || tag.equals("ComposerAttachmentCardImpl")
                || tag.equals("ComposerEyebrowSurface") || tag.equals("ComposerEyebrowBanner")
                || tag.equals("ConversationBannerInfoCard") || tag.equals("ConversationBannerCard")
                || tag.equals("ConversationBannerOutlinedCard") || tag.equals("ComposerTipBanner")
                || tag.equals("ActionChip") || tag.equals("SystemHintChip") || tag.equals("SystemHintChipImpl")
                || tag.equals("UpsellAssistChip")
                || tag.equals("FilterChip") || tag.equals("SitesHomeTabs")
                || tag.equals("LibraryBrowserCollectionTabs") || tag.equals("LibraryAllFolderFilters")
                || tag.equals("ProjectListFilters") || tag.equals("ProjectHomeTabs")
                || tag.equals("ListTabs") || tag.equals("Tabs")
                || tag.equals("ScheduledAutomationsFilterTrigger");
    }

    public static boolean searchBarTag(String tag) {
        return tag != null && (tag.contains("SearchBar") || tag.contains("SearchPill") || tag.contains("SearchEntry"));
    }

    public static boolean slidingPillRowTag(String tag) {
        return "CodexRemoteHomeHostSelector".equals(tag)
                || "PillTabRow".equals(tag)
                || "PagerPillTabRow".equals(tag)
                || "PagerTabRow".equals(tag)
                || "SiteTrafficAnalyticsRangeSelector".equals(tag);
    }

    public static boolean bubbleTag(String tag) {
        if (tag == null) return false;
        return tag.equals("MessageBubble") || tag.equals("MaybeMessageBubble")
                || tag.equals("BubbleContent")
                || tag.equals("CalpicoTextMessageBubble") || tag.equals("CalpicoTextMessageBubbleImpl")
                || tag.equals("CalpicoUserMessageContent")
                || tag.equals("AssistantQuoteMessageBubble")
                || tag.equals("RemoteBubble") || tag.equals("CodexRemoteAsyncQuestionReplyBubble");
    }

    public static boolean codeBlockTag(String tag) {
        if (tag == null) return false;
        return tag.equals("CodeBlock") || tag.equals("CodeBlockImpl")
                || tag.equals("CodeBlockWithPreviewOverlay")
                || tag.equals("CalpicoMessageCodeBlock")
                || tag.equals("SharedCodeBlockPreview")
                || tag.equals("FullscreenCodeBlockPreviewPage");
    }

    public static boolean aiThinkingTag(String tag) {
        if (tag == null) return false;
        return tag.equals("ThinkingPlaceholderMessageContent")
                || tag.equals("ThinkingWithDotPlaceholderMessageContent")
                || tag.equals("ResponseLeadingDotPlaceholderMessageContent")
                || tag.equals("PlaceholderMessageContent")
                || tag.equals("CotV5ThinkingPlaceholderRow")
                || tag.equals("CotV5ActiveTextRow")
                || tag.equals("CotV5ActiveBrowserScreenshotRow")
                || tag.equals("CotV5FadeInRow")
                || tag.equals("DriftLoadingDotsContent")
                || tag.equals("DriftLoadingDotsImpl")
                || tag.equals("RippleLoadingDotsImpl")
                || tag.equals("DotsTypingCapsule")
                || tag.equals("CalpicoItemTypingIndicator")
                || tag.equals("CalpicoTypingRowImpl")
                || tag.equals("CalpicoGenerationProgress")
                || tag.equals("StreamingDotWatch")
                || tag.equals("Generating")
                || tag.equals("AppBlockStreamingInlineContent");
    }

    public static boolean aiStreamingTextTag(String tag) {
        if (tag == null) return false;
        return tag.equals("MessageMarkdownContent")
                || tag.equals("CalpicoMessageTextContent")
                || tag.equals("ReasoningMarkdownText")
                || tag.equals("CodexMarkdownContent");
    }

    public static boolean cardTag(String tag) {
        if (tag == null) return false;
        return tag.equals("YouItemCard")
                || tag.equals("WorkspaceExploreCard") || tag.equals("DotsAssistantSetupCard")
                || tag.equals("PublicDotListCard") || tag.equals("CalpicoDotApprovalCard")
                || tag.equals("CustomDictionarySettingsScreenImpl")
                || tag.endsWith("SettingsScreen") || tag.endsWith("SettingsContent")
                || tag.equals("DotsCustomizeContent") || tag.equals("DotsCustomizeScreen")
                || tag.equals("DotsConnectionsContent") || tag.equals("DotsConnectionsScreen")
                || tag.equals("DotsBehaviorContent") || tag.equals("DotsDevicesContent")
                || tag.equals("DotsLocationContent") || tag.equals("DotsLocationCard")
                || tag.equals("DotsBrainContent") || tag.equals("DotsComputerScreenContent")
                || tag.equals("DotsComputerRow") || tag.equals("DotsConnectionListItem")
                || tag.equals("MemoryCustomInstructionsScreenContent")
                || tag.equals("LibraryFileCard") || tag.equals("LibraryFileCardContent")
                || tag.equals("LibraryItemCard") || tag.equals("LibraryPagePreviewCard")
                || tag.equals("PagePreviewCard") || tag.equals("LibraryPageItem")
                || tag.equals("CalpicoFileCard") || tag.equals("CalpicoFileCardContent")
                || tag.equals("RecentFileCard")
                || tag.equals("LibraryCollectionCardContent") || tag.equals("LibraryFileItem")
                || tag.equals("LibraryAllItem") || tag.equals("LibraryDirectoryListItem")
                || tag.equals("LibraryDirectoryListItemContent") || tag.equals("SpacesCatalogRow")
                || tag.equals("SpacesListRow")
                || tag.equals("RedesignedScheduledAutomationCard") || tag.equals("LegacyScheduledAutomationCard")
                || tag.equals("RedesignedScheduledAutomationSuggestionCard")
                || tag.equals("LegacyScheduledAutomationSuggestionCard")
                || tag.equals("AutomationTaskCard") || tag.equals("AutomationTaskCardImpl")
                || tag.equals("AutomationGoalCard") || tag.equals("ScheduledAutomationRow")
                || tag.equals("ScheduledAutomationListRow")
                || tag.equals("RedesignedScheduledAutomationsContent")
                || tag.equals("LegacyScheduledAutomationsContent") || tag.equals("DotsScheduledContent")
                || tag.equals("InstalledPluginsRail") || tag.equals("DirectoryCard")
                || tag.equals("DirectoryCardContainer") || tag.equals("DirectoryCardWithInlineTitle")
                || tag.equals("DirectoryCardWithThumbnail") || tag.equals("DirectoryListItem")
                || tag.equals("DirectoryListItemContent") || tag.equals("DirectoryRow")
                || tag.equals("DirectorySection") || tag.equals("ConnectPluginRow")
                || tag.equals("PluginsDirectoryRootScaffold") || tag.equals("PluginsDirectoryScreen")
                || tag.equals("PluginsDirectoryHomeScreen") || tag.equals("AppsDirectoryScreen")
                || tag.equals("PersonalPluginListScreen")
                || tag.equals("SitesEndResourceCard") || tag.equals("SitesEndResourceCardContent")
                || tag.equals("SitesEndResourceCardImpl") || tag.equals("SitesScreenshotCardContent")
                || tag.equals("SitesAccessGroupRow") || tag.equals("SitesAccessPersonRow")
                || tag.equals("ProjectListItem") || tag.equals("ProjectListItemImpl")
                || tag.equals("ProjectListProjectRow") || tag.equals("ExpandedProjectListItem");
    }

    public static boolean exploreSubpageTag(String tag) {
        if (tag == null) return false;
        return tag.equals("ExploreScreen")
                || tag.equals("SitesHomeContent") || tag.equals("SitesHomeScreen")
                || tag.equals("SpacesScaffold") || tag.equals("SpacesHomeContent") || tag.equals("SpacesHomeScreen")
                || tag.equals("LibraryBrowserScreen") || tag.equals("LibraryBrowserContent") || tag.equals("LibraryContent")
                || tag.equals("ProjectListScreenContent") || tag.equals("ProjectListScreen")
                || tag.equals("RedesignedScheduledAutomationsContent")
                || tag.equals("LegacyScheduledAutomationsContent")
                || tag.equals("ScheduledAutomationsScreen") || tag.equals("DotsScheduledContent")
                || tag.equals("DotsCustomizeContent") || tag.equals("DotsCustomizeScreen")
                || tag.equals("DotsConnectionsContent") || tag.equals("DotsConnectionsScreen")
                || tag.equals("DotsBehaviorContent") || tag.equals("DotsDevicesContent")
                || tag.equals("DotsLocationContent") || tag.equals("DotsBrainContent")
                || tag.equals("DotsComputerScreenContent")
                || tag.equals("MemoryCustomInstructionsScreenContent")
                || tag.equals("PluginsDirectoryRootScaffold") || tag.equals("PluginsDirectoryScreen")
                || tag.equals("PluginsDirectoryHomeScreen") || tag.equals("AppsDirectoryScreen")
                || tag.equals("PersonalPluginListScreen");
    }

    public static boolean buttonTag(String tag) {
        return tag.equals("ConversationTopBar") || tag.equals("ConversationTopBarIconButton")
                || tag.equals("ConversationTopBarNewChatButton") || tag.equals("ConversationTopBarNewChat")
                || tag.equals("ConversationTopBarAction") || tag.equals("ConversationShareButton")
                || tag.equals("TopShareButton") || tag.equals("ConversationTitleMenuButton")
                || tag.equals("MainScreenTopBar") || tag.equals("TabTopBar") || tag.equals("TopBar")
                || tag.equals("TopAppBar") || tag.equals("DirectoryTopBar")
                || tag.equals("AllChatsTopBar") || tag.equals("ConversationEditingTopBar")
                || tag.equals("ExploreTopBar") || tag.equals("SimpleDotControl")
                || tag.equals("ActivityDetailTopBar") || tag.equals("BusinessDetailsTopBar")
                || tag.equals("SecurityDetailTopBar")
                || tag.equals("SkillsDetailsTopBar") || tag.equals("WritingBlockEditTopBar")
                || tag.equals("WritingBlockEditorToolbar")
                || tag.equals("CalpicoAnswerExpansionTopBar")
                || tag.equals("CodexRemoteHomeTopBar") || tag.equals("CodexRemoteHomeTopBarContent")
                || tag.equals("CodexRemoteNewThreadTopBar") || tag.equals("CodexRemoteNewThreadTopBarContent")
                || tag.equals("CodexRemoteProjectTopBar") || tag.equals("CodexRemoteProjectTopBarContent")
                || tag.equals("CodexRemoteTopBarStatusAction")
                || tag.equals("TopBarNavButton") || tag.equals("TopBarButton")
                || tag.equals("TopBarUpgradeButton") || tag.equals("UpgradeToPlusButton")
                || tag.equals("NewChatButton") || tag.equals("TempChatButton")
                || tag.equals("TemporaryChatActionsMenuButton") || tag.equals("BackButton")
                || tag.equals("BottomSearchBarCloseButton") || tag.equals("BeaconModalCloseButton")
                || tag.equals("ScrollToBottomButton") || tag.equals("ScrollToBottom")
                || tag.equals("SearchJumpButton")
                || tag.equals("SidebarMenuIcon") || tag.equals("SidebarLogoButton")
                || tag.equals("MainTabSidebarMenuButton") || tag.equals("VoiceModeSidebarMenuButton")
                || tag.equals("VoiceModeTopAppBarMicButton") || tag.equals("VoiceModeTopAppBarVideoButton")
                || tag.equals("VoiceCameraControlButton")
                || tag.equals("VoiceFilledIconButton") || tag.equals("VoiceActionMicButton")
                || tag.equals("SwitchCameraButton") || tag.equals("TorchButton")
                || tag.equals("ConversationImageShopIconButton") || tag.equals("BrowserViewerIconButton")
                || tag.equals("VisualizationExpansionButton")
                || tag.equals("ComposerIconButton") || tag.equals("ComposerAttachButton")
                || tag.equals("ComposerAttachmentsButton") || tag.equals("ComposerAttachmentsButtonImpl")
                || tag.equals("ComposerDictationButton") || tag.equals("ComposerActionButton")
                || tag.endsWith("TopBar") || tag.endsWith("TopAppBar");
    }

    public static boolean menuTag(String tag) {
        if (tag.contains("StyleSheet")
                || tag.contains("ContextMenuBox")
                || tag.equals("CustomDictionaryTextContextMenuBox")
                || tag.equals("SidebarLayout")
                || tag.equals("CollapsibleSidebarLayout")
                || tag.equals("ConversationSidebarLayout")
                || tag.equals("SidebarContentWithTabBar")
                || tag.equals("SidebarContentWithEffects")
                || tag.equals("ModalOverlayBackground")) return false;
        return tag.startsWith("Sidebar") || tag.equals("ConversationSidebar") || tag.equals("ConversationSidebarContent")
                || tag.equals("FlowSidebarMaterialSurface")
                || tag.equals("SidebarContentLayer")
                || tag.equals("DrawerContent") || tag.equals("DrawerSurface")
                || tag.contains("PopupMenu") || tag.contains("ContextMenu")
                || tag.contains("Dropdown") || tag.contains("Popover")
                || tag.contains("BottomSheet")
                || tag.endsWith("Sheet") || tag.endsWith("SheetContent")
                || tag.endsWith("SheetSurface") || tag.endsWith("SheetLayout") || tag.endsWith("SheetHost")
                || tag.endsWith("Dialog") || tag.endsWith("DialogContent")
                || tag.endsWith("DialogSurface") || tag.endsWith("DialogImpl")
                || tag.contains("Modal")
                || tag.equals("ModelPickerSliderPopup") || tag.equals("ModelPickerSliderPopupLayout")
                || tag.equals("TooltipPopup") || tag.equals("FloatingPanel") || tag.equals("FloatingBarView")
                || tag.endsWith("Menu") || tag.endsWith("MenuContent") || tag.endsWith("MenuContainer");
    }

    public static boolean settingsTag(String tag) {
        return tag != null && (tag.equals("YouScreen") || tag.contains("Settings"));
    }

    /** Tags belonging to audio dictation / playback waveforms whose animated bars must never be treated as text cursors. */
    public static boolean waveformTag(String tag) {
        if (tag == null) return false;
        return tag.contains("Waveform")
                || tag.contains("DictationPanel")
                || tag.contains("AudioVisualizer")
                || tag.contains("RecordingPanel")
                || tag.equals("RecordingPanelWaveformImpl")
                || tag.equals("ComposerDictationWaveform")
                || tag.equals("SearchDictationPanel");
    }

    public static boolean isMenu(int kind) {
        return kind == MENU || kind == COMPOSER_MENU;
    }

    public static boolean supportsLiquid(int kind) {
        return kind == INPUT || kind == BUTTON || kind == SWITCH || kind == VOICE
                || kind == MODE_TRACK || kind == SELECTED_TAB || kind == COMPOSER_MENU
                || kind == MENU || kind == PILL || kind == SETTINGS_CARD || kind == TAB_BAR
                || kind == USER_BUBBLE || kind == CODE_BLOCK;
    }

    /** Android 12L has its own frost switch. On newer systems the master switch
     * also disables the legacy fallback, including for saved configurations. */
    public static boolean useFrostedControls(int sdk, boolean liquidEnabled, boolean frostedEnabled) {
        return frostedEnabled && (sdk < 33 || liquidEnabled);
    }

    public static boolean materialEnabled(int kind, boolean frosted, boolean liquid) {
        return frosted || (liquid && supportsLiquid(kind));
    }

    /**
     * Whether a Liquid Glass surface should record underlying screen body content into its lens backdrop.
     * Keep pure FlowRenderer/Wallpaper glass on the composer input, composer attachment popups, and
     * popup menu cards so chat messages, the composer bar, and the bottom tab bar never bleed behind
     * menu items or typed text, while preserving live underlying refraction on top-bar buttons, pills,
     * and the bottom tab bar.
     */
    public static boolean includeSceneBody(int role, boolean sidebarDrawer, boolean inSettings, boolean compactMenuControl) {
        return includeSceneBody(role, sidebarDrawer, inSettings, compactMenuControl, false);
    }

    public static boolean includeSceneBody(int role, boolean sidebarDrawer, boolean inSettings,
                                           boolean compactMenuControl, boolean pureFlowTopChrome) {
        return role != INPUT
                && role != COMPOSER_MENU
                && !sidebarDrawer
                && role != SETTINGS_CARD
                && role != USER_BUBBLE
                && role != CODE_BLOCK
                && !(inSettings && role != PILL)
                && !(pureFlowTopChrome && (role == BUTTON || role == PILL || role == SWITCH || role == VOICE))
                && !compactMenuControl;
    }

    public static boolean composerLens(int role, float width, float height, float density) {
        return role == INPUT && width >= 140 * density && height >= 40 * density;
    }

    public static boolean pillLens(int role, float width, float height, float density) {
        return role == PILL && width >= 44 * density && width <= 640 * density
                && height >= 26 * density && height <= 96 * density;
    }

    public static boolean composerShadowSurface(float width, float height, float density) {
        return density > 0 && Float.isFinite(width) && Float.isFinite(height)
                && width >= 140 * density && height >= 36 * density && height <= 420 * density
                && width >= .85f * height;
    }

    public static boolean liquidShadowSurface(int role, float width, float height, float density) {
        if (density <= 0 || !Float.isFinite(width) || !Float.isFinite(height)) return false;
        if (role == INPUT) return composerShadowSurface(width, height, density);
        if (role == PILL) return pillLens(role, width, height, density);
        if (role == BUTTON || role == SWITCH || role == SELECTED_TAB) {
            return width >= 28 * density && width <= 280 * density
                    && height >= 28 * density && height <= 88 * density;
        }
        if (role == COMPOSER_MENU || role == MENU || role == SETTINGS_CARD || role == CODE_BLOCK) {
            return width >= 120 * density && width <= 680 * density
                    && height >= 36 * density && height <= 1500 * density;
        }
        if (role == USER_BUBBLE) {
            return width >= 36 * density && width <= 380 * density
                    && height >= 28 * density && height <= 1500 * density;
        }
        return false;
    }

    public static boolean modeTrack(int role, float width, float height, float density) {
        return role == MODE_TRACK && width >= 106 * density && width <= 272 * density
                && height >= 28 * density && height <= 72 * density && width >= 2.65f * height;
    }

    public static boolean selected(int kind, float width, float height, float density, int color, boolean dark) {
        return kind == SELECTED_TAB && width >= 34 * density && width <= 360 * density
                && height >= 24 * density && height <= 64 * density;
    }

    public static boolean inject(String tag) {
        return "FlowSidebarMaterialSurface".equals(tag)
                || "MainTabBarContent".equals(tag)
                || "MainTabBarLayout".equals(tag);
    }

    public static boolean suppressBoundaryFade(int kind, boolean insideChatRoot) {
        if (isMenu(kind) || kind == EXCLUDE || kind == PLAIN_BUTTON) return false;
        return kind == INPUT || kind == PILL || insideChatRoot;
    }

    public static int inherit(int nearest, int ancestor) {
        if (nearest == EXCLUDE || ancestor == EXCLUDE) return EXCLUDE;
        return nearest == NONE ? ancestor : nearest;
    }

    public static boolean sidebarSurface(float width, float height, float density) {
        return density > 0 && width >= 180 * density && height >= 240 * density
                && width <= 680 * density && height <= 1600 * density;
    }

    public static boolean composerButton(String tag) {
        return "ComposerAttachButton".equals(tag) || "ComposerAttachmentsButton".equals(tag)
                || "ComposerAttachmentsButtonImpl".equals(tag) || "ComposerIconButton".equals(tag)
                || "ComposerDictationButton".equals(tag) || "ComposerActionButton".equals(tag)
                || "ComposerVoiceButton".equals(tag);
    }

    public static boolean panelPathEligible(int kind, float width, float height, float scopeWidth, float scopeHeight,
                                            float density, int color, boolean dark) {
        boolean container = composerLens(kind, width, height, density)
                || pillLens(kind, width, height, density)
                || modeTrack(kind, width, height, density)
                || selected(kind, width, height, density, color, dark)
                || kind == USER_BUBBLE && width >= 36 * density && height >= 28 * density
                || kind == CODE_BLOCK && width >= 120 * density && height >= 44 * density
                || (isMenu(kind) || kind == SETTINGS_CARD)
                        && (width >= 140 * density && height >= 36 * density || width >= 120 * density && height >= 72 * density);
        return container && eligible(kind, width, height, scopeWidth, scopeHeight, density, color, dark);
    }

    public static boolean eligible(int kind, float width, float height, float scopeWidth,
                                   float scopeHeight, float density, int color, boolean dark) {
        if (kind == NONE || kind == EXCLUDE || kind == PLAIN_BUTTON || density <= 0
                || !Float.isFinite(width) || !Float.isFinite(height)) return false;
        boolean menu = isMenu(kind) || kind == SETTINGS_CARD;
        boolean bubble = kind == USER_BUBBLE;
        boolean codeBlock = kind == CODE_BLOCK;
        float minDim = kind == PILL ? 26 * density : 28 * density;
        float maxHeight = (codeBlock ? 3600 : (menu || bubble) ? 1600 : kind == INPUT ? 1200 : kind == PILL ? 96 : 240) * density;
        if (width < minDim || height < minDim || height > maxHeight) return false;
        float coverage = kind == SWITCH ? .25f : kind == PILL ? .62f : .68f;
        if (width < scopeWidth * coverage || height < scopeHeight * .6f) return false;
        if ((menu || codeBlock) && width > 680 * density) return false;
        if (kind == SETTINGS_CARD && width < 100 * density) return false;
        if (bubble && (width < 36 * density || width > 380 * density)) return false;
        if (codeBlock && (width < 120 * density || height < 44 * density)) return false;
        if (kind == PILL && (width < 44 * density || width > 640 * density)) return false;
        if (kind != INPUT && kind != PILL && !menu && !bubble && !codeBlock && (width > 280 * density || height > 88 * density)) return false;
        int a = color >>> 24;
        if (a < 20) return false;
        if (kind == MODE_TRACK) return a >= 160 && modeTrack(kind, width, height, density);
        if (menu && a < 160) return false;
        if (bubble && a < 120) return false;
        if (codeBlock && a < 140) return false;
        if (kind == PILL && a < 20) return false;
        int r = (color >>> 16) & 255, g = (color >>> 8) & 255, b = color & 255;
        if (kind == SELECTED_TAB && a >= 160) return true;
        // A tagged, full-size panel, code block, or search bar is a backdrop even when near-black or near-white.
        if ((kind == INPUT && width >= 140 * density && height >= 40 * density
                || kind == PILL && (width >= 120 * density && height >= 34 * density && a >= 28
                        || width >= 44 * density && height >= 26 * density && a >= 20 && a <= 160)
                || codeBlock && width >= 120 * density && height >= 44 * density && a >= 140
                || menu && (width >= 140 * density && height >= 36 * density || width >= 120 * density && height >= 72 * density))
                && (kind == PILL || codeBlock || a >= 160)) return true;
        // Black vectors in light mode, and white vectors in dark mode, retain their paints.
        if (!dark && r < 65 && g < 65 && b < 65) return false;
        if (dark && r > 220 && g > 220 && b > 220) return false;
        return true;
    }

    public static boolean composerBackground(float width, float height, float scopeWidth, float scopeHeight,
                                             float density, int color) {
        return composerLens(INPUT, width, height, density) && (color >>> 24) >= 224
                && width >= scopeWidth * .90f && height >= scopeHeight * .86f;
    }

    public static boolean duplicateComposerBacking(int color, boolean clearCenter) {
        if ((color >>> 24) >= 160) return true;
        if (!clearCenter || (color >>> 24) < 20) return false;
        int r = (color >>> 16) & 255, g = (color >>> 8) & 255, b = color & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 42;
    }

    public static boolean sameComposerSurface(float left, float top, float right, float bottom,
                                              float otherLeft, float otherTop, float otherRight, float otherBottom,
                                              float density) {
        float inset = 6f * density;
        return Math.abs(left - otherLeft) < inset && Math.abs(top - otherTop) < inset
                && Math.abs(right - otherRight) < inset && Math.abs(bottom - otherBottom) < inset;
    }

    /**
     * Restores ChatGPT 1.2026.363's washed-out secondary PopupMenuItem ink (#5D5D5D / #DFDFDF)
     * back to crisp primary ink (#0D0D0D / #FFFFFF) while leaving destructive red, custom colors,
     * and the native 0.38x disabled alpha completely untouched.
     */
    public static long popupMenuItemColor(long packedColor) {
        if (packedColor == 0xff5d5d5d00000000L) return 0xff0d0d0d00000000L;
        if (packedColor == 0xffdfdfdf00000000L) return 0xffffffff00000000L;
        return packedColor;
    }
}
