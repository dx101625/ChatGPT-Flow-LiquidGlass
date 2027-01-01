import app.chatgpt.flow.GlassPolicy;
import app.chatgpt.flow.ComposerOptics;
import app.chatgpt.flow.ComposeSymbols;
class GlassPolicyTest {
 static void ok(boolean b,String label){if(!b)throw new AssertionError(label);}
 static boolean fill(int k,float w,float h,float sw,float sh,int color){return GlassPolicy.eligible(k,w,h,sw,sh,1,color,false);}
 public static void main(String[] args){
  ok(fill(GlassPolicy.BUTTON,48,48,48,48,0xffffffff),"Top circular buttons");
  ok(fill(GlassPolicy.SWITCH,180,48,180,48,0xffe6e6e6),"Chat/work track");
  ok(fill(GlassPolicy.SWITCH,86,40,180,48,0xffffffff),"Selected tab indicator");
  ok(fill(GlassPolicy.INPUT,370,54,370,54,0xffffffff),"Input bar");
  ok(GlassPolicy.composerLens(GlassPolicy.INPUT,370,48,1),"Collapsed composer thick glass");
  ok(GlassPolicy.composerLens(GlassPolicy.INPUT,740,172,2),"Expanded composer thick glass at scaled density");
  ok(!GlassPolicy.composerLens(GlassPolicy.COMPOSER_MENU,256,317,1),"Attachment card retains its own material");
  // A fresh preference file, a legacy backup and an optical preset can disagree on glass_enabled.
  for(boolean frost : new boolean[]{false,true}){
   for(boolean liquid : new boolean[]{false,true}){
    ok(GlassPolicy.useFrostedControls(32,liquid,frost)==frost,"12L honors its independent frost switch");
   }
   for(int sdk=33;sdk<=36;sdk++){
    boolean disabled=GlassPolicy.useFrostedControls(sdk,false,frost);
    ok(!disabled,"Master off blocks fallback frost for both values of glass_enabled");
    ok(GlassPolicy.useFrostedControls(sdk,true,frost)==frost,"Master on preserves the original fallback");
    for(int kind : new int[]{GlassPolicy.INPUT,GlassPolicy.BUTTON,GlassPolicy.MENU,GlassPolicy.TAB_BAR}){
     ok(!GlassPolicy.materialEnabled(kind,disabled,false),"Master off restores native controls");
     ok(GlassPolicy.materialEnabled(kind,GlassPolicy.useFrostedControls(sdk,true,frost),true),"Master on keeps liquid optics");
    }
   }
  }
  ok(GlassPolicy.materialEnabled(GlassPolicy.INPUT,false,true),"Liquid composer without frosted overlay");
  ok(GlassPolicy.materialEnabled(GlassPolicy.COMPOSER_MENU,false,true),"Attachment liquid glass without frost");
  ok(GlassPolicy.materialEnabled(GlassPolicy.MENU,false,true),"Menus, sidebar, sheets and dialogs use clear liquid glass");
  ok(GlassPolicy.materialEnabled(GlassPolicy.PILL,false,true),"Search bars and floating pills use clear liquid glass");
  ok(GlassPolicy.materialEnabled(GlassPolicy.MENU,true,false),"Generic menu uses independent frost");
  ok(!GlassPolicy.materialEnabled(GlassPolicy.INPUT,false,false),"Both disabled returns to native composer");
  ok(GlassPolicy.kind("ScrollToBottomButton")==GlassPolicy.BUTTON && fill(GlassPolicy.BUTTON,44,44,44,44,0xffffffff),"Scroll-to-bottom floating droplet");
  ok(GlassPolicy.kind("ConversationSearchBar")==GlassPolicy.PILL && fill(GlassPolicy.PILL,256,40,256,40,0x28767680),"Sidebar translucent search bar pill");
  ok(GlassPolicy.kind("SettingsSearchBar")==GlassPolicy.PILL && fill(GlassPolicy.PILL,340,46,340,46,0xfff2f2f7),"Settings search bar capsule");
  ok(GlassPolicy.kind("SuggestionPill")==GlassPolicy.PILL && fill(GlassPolicy.PILL,168,38,168,38,0xffffffff),"Home suggestion capsule");
  ok(GlassPolicy.kind("AlertDialogSurface")==GlassPolicy.MENU && fill(GlassPolicy.MENU,312,220,312,220,0xffffffff),"Alert dialog liquid glass card");
  ok(GlassPolicy.kind("VoiceSelectionSheet")==GlassPolicy.MENU && !GlassPolicy.menuTag("AdoptedStyleSheet"),"Sheet surfaces without stylesheet false positives");
  ok(GlassPolicy.kind("ModelPickerSliderPopup")==GlassPolicy.MENU,"Model picker popup uses liquid glass");
  ok(GlassPolicy.liquidShadowSurface(GlassPolicy.PILL,256,40,1) && GlassPolicy.liquidShadowSurface(GlassPolicy.BUTTON,44,44,1),"Clear shadow suppression covers pills and floating buttons");
  ComposerOptics pureCrystal = new ComposerOptics(98,74,0,68);
  ComposerOptics prism = new ComposerOptics(96,96,95,92);
  ok(pureCrystal.dispersionScale()==0f && prism.dispersionScale()>1f,"4D dispersion slider supports zero-rainbow crystal and high prism");
  ok(prism.highlightScale()>pureCrystal.highlightScale() && prism.refractionScale()>pureCrystal.refractionScale(),"4D highlight and refraction scales follow sliders");
  ok(ComposeSymbols.isSupportedBuild(2636300) && ComposeSymbols.isSupportedBuild(2635606) && ComposeSymbols.isSupportedBuild(2634921) && ComposeSymbols.isSupportedBuild(2634224) && ComposeSymbols.isSupportedBuild(2633521) && ComposeSymbols.isSupportedBuild(2632815) && ComposeSymbols.isSupportedBuild(2630709) && !ComposeSymbols.isSupportedBuild(2699999),"Strict build whitelist validation");
  ComposerOptics normal = new ComposerOptics(55,65);
  ComposerOptics clearer = new ComposerOptics(80,65);
  ComposerOptics stronger = new ComposerOptics(55,90);
  ok(clearer.centerOpacity(false)<normal.centerOpacity(false)
     && clearer.centerOpacity(true)<normal.centerOpacity(true)
     && clearer.edgeGain()==normal.edgeGain(),"Transparency does not change edge gain");
  ok(stronger.edgeGain()>normal.edgeGain()
     && stronger.centerOpacity(false)==normal.centerOpacity(false),"Edge strength does not change center opacity");
  ok(new ComposerOptics(1000,-1).centerOpacity(false)==new ComposerOptics(100,0).centerOpacity(false),"Clamp imported transparency");
  ComposerOptics clear = new ComposerOptics(ComposerOptics.DEFAULT_TRANSPARENCY,ComposerOptics.DEFAULT_REFRACTION);
  ok(clear.centerOpacity(false)==0f && clear.centerOpacity(true)==0f,"Clear preset draws no center in either theme");
  ok(clear.tintScale(false)==0f && clear.tintScale(true)==0f,"Clear preset applies zero milky tint in either theme");
  ok(new ComposerOptics(70,78).tintScale(false)>0f,"Lower transparency retains smooth optical tint");
  ok(new ComposerOptics(89,72).centerOpacity(false)>0f && new ComposerOptics(90,72).centerOpacity(false)==0f,
     "Clear threshold preserves background exactly; lower values retain a backing");
  ok(GlassPolicy.duplicateComposerBacking(0x64f4eef6,true),"Clear mode removes matched neutral secondary fills");
  ok(!GlassPolicy.duplicateComposerBacking(0x64f4eef6,false),"Lower transparency keeps the original translucent feedback");
  ok(!GlassPolicy.duplicateComposerBacking(0x646042de,true),"Keep colored translucent feedback");
  ok(GlassPolicy.composerShadowSurface(1200,274,3.3f),"Expanded composer in the ColorOS screenshot");
  ok(GlassPolicy.composerShadowSurface(370,44,1),"Collapsed input keeps its clear rim");
  ok(!GlassPolicy.composerShadowSurface(132,132,3.3f),"Leave round action shadows alone");
  ok(!GlassPolicy.composerShadowSurface(1200,1840,3.3f),"Do not remove full conversation or drawer shadows");
  ok(new ComposerOptics(92,0).edgeGain()==0f && new ComposerOptics(92,100).edgeGain()==1f,"Use the full displacement range");
  ok(fill(GlassPolicy.INPUT,340,360,340,360,0xff303030),"Input with image and multiple lines exceeds old 240dp limit");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.INPUT,340,220,340,220,1,0xff303030,true),"Multiline composer custom path");
  ok(GlassPolicy.eligible(GlassPolicy.MENU,288,804,288,804,1,0xff212121,true),"Dark drawer");
  ok(GlassPolicy.eligible(GlassPolicy.MENU,288,804,288,804,1,0xffffffff,true),"Dark drawer shader uses white paint mask");
  ok(fill(GlassPolicy.MENU,288,804,288,804,0xff212121),"Tagged drawer still works before palette theme updates");
  ok(!GlassPolicy.eligible(GlassPolicy.PLAIN_BUTTON,48,48,48,48,1,0xff303030,true),"Plain composer button keeps original paint");
  ok(GlassPolicy.kind("ComposerVoiceButton")==GlassPolicy.PLAIN_BUTTON,"Keep native blue send and voice action");
  ok(GlassPolicy.kind("ComposerDictationButton")==GlassPolicy.PLAIN_BUTTON,"Keep native microphone");
  ok(GlassPolicy.inherit(GlassPolicy.INPUT,GlassPolicy.BUTTON)==GlassPolicy.INPUT,"A broad parent cannot cap resized composer at button height");
  ok(GlassPolicy.inherit(GlassPolicy.PLAIN_BUTTON,GlassPolicy.INPUT)==GlassPolicy.PLAIN_BUTTON,"Nested native action never inherits composer glass");
  ok(GlassPolicy.inherit(GlassPolicy.INPUT,GlassPolicy.EXCLUDE)==GlassPolicy.EXCLUDE,"Preserve scrims and selection handles");
  ok(GlassPolicy.sidebarSurface(288,804,1),"Paint full dark sidebar content");
  ok(!GlassPolicy.sidebarSurface(288,76,1),"Do not mistake SidebarFooter for the full panel");
  ok(fill(GlassPolicy.VOICE,36,36,40,40,0xff4168e9),"Top voice action");
  ok(!fill(GlassPolicy.BUTTON,4,20,40,40,0xffffffff),"Keep voice waveform");
  ok(!fill(GlassPolicy.BUTTON,24,24,24,24,0xff000000),"Keep menu glyph");
  ok(!fill(GlassPolicy.BUTTON,48,48,48,48,0xff000000),"Keep dark icon fill");
  ok(!fill(GlassPolicy.NONE,370,54,370,54,0xffffffff),"Do not restyle messages");
  ok(!fill(GlassPolicy.BUTTON,390,700,390,700,0xffffffff),"Do not restyle whole page");
  ok(!fill(GlassPolicy.INPUT,2,30,300,48,0xff000000),"Keep text cursor");
  ok(GlassPolicy.kind("ConversationTopBarIconButton")==GlassPolicy.BUTTON,"Top tag");
  ok(GlassPolicy.kind("WorkModeToggle")==GlassPolicy.SWITCH,"Mode switch tag");
  ok(GlassPolicy.kind("SegmentedPillTabRow")==GlassPolicy.MODE_TRACK,"Mode track is independent from the selection");
  ok(GlassPolicy.materialEnabled(GlassPolicy.MODE_TRACK,false,true),"Track is styled with the clear preset and frost disabled");
  ok(GlassPolicy.eligible(GlassPolicy.MODE_TRACK,510,132,510,132,3.3f,0xffe8e8e8,false),"Screenshot mode track dimensions");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.MODE_TRACK,510,132,510,132,3.3f,0xffe8e8e8,false),"Track can use the native path");
  ok(!GlassPolicy.eligible(GlassPolicy.MODE_TRACK,244,107,244,107,3.3f,0xffe8e8e8,false),"A mode tab is not mistaken for the track");
  ok(!GlassPolicy.eligible(GlassPolicy.MODE_TRACK,510,132,510,132,3.3f,0x33000000,false),"Keep native tab feedback paint");
  ok(GlassPolicy.combine(GlassPolicy.SELECTED_TAB,GlassPolicy.MODE_TRACK)==GlassPolicy.SELECTED_TAB,"Keep the moving selection role within the track");
  ok(GlassPolicy.composerBackground(1200,272,1200,272,3.3f,0xffeeeeee),"Measured native composer fill accepts the lens");
  ok(!GlassPolicy.composerBackground(1228,298,1300,368,3.3f,0xffeeeeee),"Footer backing with insets is not the composer");
  ok(!GlassPolicy.composerBackground(1200,272,1200,272,3.3f,0x90eeeeee),"Composer tint or highlight is not another lens");
  ok(GlassPolicy.sameComposerSurface(36,1332,1236,1606,45,1350,1227,1596,3.3f),"Nested paint within the same composer does not add a second edge");
  ok(!GlassPolicy.sameComposerSurface(36,1332,1236,1606,36,1232,1236,1606,3.3f),"Expanded geometry gets its own outline");
  ok(GlassPolicy.kind("MultilineComposerLayout")==GlassPolicy.INPUT,"Input tag");
  ok(GlassPolicy.kind("CustomDictionaryTextContextMenuBox")==GlassPolicy.NONE && GlassPolicy.kind("ComposerTextField")==GlassPolicy.INPUT && GlassPolicy.kind("SimpleTextField")==GlassPolicy.INPUT,"Text context menu wrapper never hijacks composer text field as MENU");
  ok(!GlassPolicy.inject("ComposerAttachButton")&&!GlassPolicy.inject("ComposerDictationButton"),"No extra circle backgrounds on composer buttons");
  ok(!GlassPolicy.inject("ComposerVoiceButton"),"Preserve voice-specific color");
  ok(GlassPolicy.combine(GlassPolicy.SWITCH,GlassPolicy.BUTTON)==GlassPolicy.SWITCH,"Preserve tab selection context");
  ok(GlassPolicy.kind("PopupMenuCard")==GlassPolicy.MENU,"Popup card tag");
  ok(GlassPolicy.isSelectionToolbar(true,1005,false),"Local floating text toolbar");
  ok(GlassPolicy.isSelectionToolbar(true,1000,true),"Toolbar tag survives OEM window changes");
  ok(GlassPolicy.isSelectionToolbar(false,1005,false),"Untagged remote selection toolbar");
  ok(!GlassPolicy.isSelectionToolbar(false,1005,true),"Keep clipped upper-panel menus");
  ok(!GlassPolicy.isSelectionToolbar(false,1000,false),"Unclipped popup alone is not a toolbar");
  ok(!GlassPolicy.isSelectionToolbar(false,1000,true),"Keep ordinary native popup glass");
  ok(fill(GlassPolicy.COMPOSER_MENU,256,317,256,317,0xffffffff),"Composer attachment menu surface");
  ok(!fill(GlassPolicy.COMPOSER_MENU,235,56,235,56,0x22000000),"Keep attachment menu row press feedback");
  ok(GlassPolicy.kind("ComposerToolsMenuContainer")==GlassPolicy.MENU,"Secondary tools menu");
  ok(GlassPolicy.kind("SettingsScreen")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("GeneralSettingsScreen")==GlassPolicy.SETTINGS_CARD && GlassPolicy.settingsTag("GeneralSettingsScreen"),"Settings grouped rows use dedicated SETTINGS_CARD pure-flow glass role");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.SETTINGS_CARD,328,48,328,48,1,0xffffffff,false) && GlassPolicy.combine(GlassPolicy.PILL,GlassPolicy.SETTINGS_CARD)==GlassPolicy.PILL && GlassPolicy.combine(GlassPolicy.BUTTON,GlassPolicy.SETTINGS_CARD)==GlassPolicy.BUTTON,"Settings cards allow flush path glass while preserving search pills and top buttons");
  ok(GlassPolicy.inject("FlowSidebarMaterialSurface") && GlassPolicy.inject("MainTabBarContent") && !GlassPolicy.inject("SidebarItem") && !GlassPolicy.inject("SettingsScreen"),"Only FlowSidebarMaterialSurface and MainTabBarContent inject sentry drawBehind");
  ok(GlassPolicy.supportsLiquid(GlassPolicy.TAB_BAR) && GlassPolicy.materialEnabled(GlassPolicy.TAB_BAR,false,true),"Floating 4-tab dock supports Apple soft Liquid Glass");
  ok(!GlassPolicy.includeSceneBody(GlassPolicy.INPUT,false,false,false) && !GlassPolicy.includeSceneBody(GlassPolicy.COMPOSER_MENU,false,false,false),"Composer and composer attachment menu use pure Flow/Wallpaper liquid glass so chat text and bottom tab bar never bleed through");
  ok(GlassPolicy.includeSceneBody(GlassPolicy.BUTTON,false,false,false) && GlassPolicy.includeSceneBody(GlassPolicy.PILL,false,false,false) && GlassPolicy.includeSceneBody(GlassPolicy.TAB_BAR,false,false,false),"Top bar buttons, pills, and bottom tab bar preserve live underlying scene refraction");
  ok(!GlassPolicy.includeSceneBody(GlassPolicy.MENU,true,false,false) && !GlassPolicy.includeSceneBody(GlassPolicy.SETTINGS_CARD,false,true,false) && !GlassPolicy.includeSceneBody(GlassPolicy.MENU,false,false,true),"Sidebar drawer, settings cards, and compact sheet buttons stay pure Flow");
  ok(!GlassPolicy.includeSceneBody(GlassPolicy.BUTTON,false,false,false,true) && !GlassPolicy.includeSceneBody(GlassPolicy.PILL,false,false,false,true) && GlassPolicy.includeSceneBody(GlassPolicy.TAB_BAR,false,false,false,true),"Dot room top buttons and name pill stay pure Flow without refracting underlying chat text while bottom tab bar retains live refraction");
  ok(GlassPolicy.kind("ConversationSidebar")==GlassPolicy.MENU,"Sidebar panel");
  ok(GlassPolicy.kind("FlowSidebarMaterialSurface")==GlassPolicy.MENU,"Sidebar shaped background modifier");
  ok(GlassPolicy.kind("ConversationSidebarContent")==GlassPolicy.MENU,"Sidebar content root");
  ok(GlassPolicy.kind("ModalDrawerSheet")==GlassPolicy.MENU && GlassPolicy.kind("DrawerSheet")==GlassPolicy.MENU && GlassPolicy.kind("DrawerContent")==GlassPolicy.MENU && GlassPolicy.kind("DrawerSurface")==GlassPolicy.MENU && fill(GlassPolicy.MENU,320,800,320,800,0xffffffff),"Standalone Material3 drawer tags map to MENU and qualify for glass rendering");
  ok(GlassPolicy.kind("SidebarLayout")==GlassPolicy.NONE && GlassPolicy.kind("CollapsibleSidebarLayout")==GlassPolicy.NONE && GlassPolicy.kind("ConversationSidebarLayout")==GlassPolicy.NONE && GlassPolicy.kind("SidebarContentWithTabBar")==GlassPolicy.NONE && GlassPolicy.kind("SidebarContentWithEffects")==GlassPolicy.NONE && GlassPolicy.kind("ModalOverlayBackground")==GlassPolicy.NONE,"Outer sidebar/modal layout wrappers never hijack main/Codex content or top bar as MENU");
  ok(GlassPolicy.kind("CodexRemoteHomeTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("CodexRemoteHomeTopBarContent")==GlassPolicy.BUTTON && GlassPolicy.kind("CodexRemoteNewThreadTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("CodexRemoteProjectTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("CodexRemoteTopBarThreadPill")==GlassPolicy.PILL && GlassPolicy.kind("CodexRemoteHostChip")==GlassPolicy.PILL,"Codex top bar buttons, thread title pill, and host filter chips retain dedicated Liquid Glass roles");
  ok(fill(GlassPolicy.PILL,64,38,64,38,0x14000000) && fill(GlassPolicy.PILL,96,38,96,38,0xffe8e8e8),"Compact translucent and solid host filter chips use Liquid Glass");
  ok(GlassPolicy.kind("ConversationEditingTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("ConversationBannerInfoCard")==GlassPolicy.PILL,"Editing top bar and conversation info banner use Liquid Glass roles");
  ok(GlassPolicy.inject("MainTabBarContent") && GlassPolicy.inject("MainTabBarLayout") && GlassPolicy.kind("ImagesComposerPanel")==GlassPolicy.INPUT && GlassPolicy.kind("SecurityDetailTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("VoiceModeTopAppBarVideoButton")==GlassPolicy.BUTTON,"ChatGPT 342 MainTabBarLayout and new UI tags map to Liquid Glass roles");
  ok(GlassPolicy.kind("ExploreBar")==GlassPolicy.NONE && GlassPolicy.kind("DirectorySearchEntry")==GlassPolicy.PILL && GlassPolicy.kind("BottomSearchBarLayout")==GlassPolicy.PILL && GlassPolicy.kind("TopAppBar")==GlassPolicy.BUTTON && GlassPolicy.kind("DirectoryTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("ExploreTopBar")==GlassPolicy.BUTTON && GlassPolicy.kind("SimpleDotControl")==GlassPolicy.BUTTON,"More/You and Directory top bars and bottom search bars map to dedicated Liquid Glass roles");
  ok(fill(GlassPolicy.BUTTON,48,48,48,48,0xffffffff) && !fill(GlassPolicy.BUTTON,412,64,412,64,0xffffffff) && GlassPolicy.liquidShadowSurface(GlassPolicy.BUTTON,48,48,1) && !GlassPolicy.liquidShadowSurface(GlassPolicy.BUTTON,412,64,1),"TopAppBar only targets floating circular/pill buttons and never full-width bar containers");
  ok(GlassPolicy.kind("YouItemCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("ExploreTile")==GlassPolicy.NONE && fill(GlassPolicy.SETTINGS_CARD,184,104,184,104,0xffffffff) && GlassPolicy.eligible(GlassPolicy.SETTINGS_CARD,184,104,184,104,1,0xff1e2028,true) && GlassPolicy.panelPathEligible(GlassPolicy.SETTINGS_CARD,184,104,184,104,1,0xffffffff,false) && GlassPolicy.liquidShadowSurface(GlassPolicy.SETTINGS_CARD,184,104,1) && !fill(GlassPolicy.SETTINGS_CARD,24,24,184,104,0xff44aaff) && !fill(GlassPolicy.SETTINGS_CARD,48,48,48,48,0xfff2f2f2),"YouItemCard uses pure-Flow SETTINGS_CARD glass while leaving inner colorful icons and tiny icon squares untouched");
  ok(GlassPolicy.kind("LibraryFileCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("LibraryItemCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("LibraryPagePreviewCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("PagePreviewCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("RedesignedScheduledAutomationCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("DotsCustomizeContent")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("DirectoryCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.kind("InstalledPluginsRail")==GlassPolicy.SETTINGS_CARD,"Tab-4 sub-page document, page, scheduled, customize, and plugin cards use pure-Flow SETTINGS_CARD glass");
  ok(GlassPolicy.kind("SitesHomeTabs")==GlassPolicy.PILL && GlassPolicy.kind("SearchBarRow")==GlassPolicy.PILL && GlassPolicy.searchBarTag("SearchBarRow") && GlassPolicy.kind("SearchPillLayout")==GlassPolicy.PILL && GlassPolicy.searchBarTag("SearchPillLayout") && GlassPolicy.kind("WorkspaceExploreCard")==GlassPolicy.SETTINGS_CARD && GlassPolicy.exploreSubpageTag("ExploreScreen") && GlassPolicy.slidingPillRowTag("PagerTabRow") && GlassPolicy.kind("LibraryBrowserCollectionTabs")==GlassPolicy.PILL && GlassPolicy.kind("ProjectListFilters")==GlassPolicy.PILL && GlassPolicy.kind("PluginsDirectorySearchEntry")==GlassPolicy.PILL && GlassPolicy.searchBarTag("PluginsDirectorySearchEntry") && GlassPolicy.slidingPillRowTag("PillTabRow") && GlassPolicy.slidingPillRowTag("PagerPillTabRow") && GlassPolicy.slidingPillRowTag("CodexRemoteHomeHostSelector") && GlassPolicy.slidingPillRowTag("SiteTrafficAnalyticsRangeSelector") && GlassPolicy.exploreSubpageTag("SitesHomeContent") && GlassPolicy.exploreSubpageTag("SpacesScaffold"),"Tab-4 sub-page filter tabs, sliding pill rows, search bars, and root scopes are classified cleanly");
  ok(GlassPolicy.kind("MessageBubble")==GlassPolicy.USER_BUBBLE && GlassPolicy.kind("CalpicoTextMessageBubbleImpl")==GlassPolicy.USER_BUBBLE && GlassPolicy.kind("CodeBlock")==GlassPolicy.CODE_BLOCK && GlassPolicy.kind("CalpicoMessageCodeBlock")==GlassPolicy.CODE_BLOCK,"User bubbles and Markdown code blocks map to dedicated pure-backdrop glass roles");
  ok(fill(GlassPolicy.USER_BUBBLE,180,48,180,48,0xfff2f2f2) && fill(GlassPolicy.USER_BUBBLE,42,36,42,36,0xff2f6fed) && !fill(GlassPolicy.USER_BUBBLE,24,24,24,24,0xfff2f2f2) && GlassPolicy.panelPathEligible(GlassPolicy.USER_BUBBLE,180,48,180,48,1,0xfff2f2f2,false),"User bubbles support both neutral and chromatic fills while ignoring tiny reaction badges");
  ok(fill(GlassPolicy.CODE_BLOCK,340,180,340,180,0xff1e1e1e) && GlassPolicy.panelPathEligible(GlassPolicy.CODE_BLOCK,340,180,340,180,1,0xfff5f5f5,false) && !fill(GlassPolicy.CODE_BLOCK,64,32,64,32,0xfff5f5f5),"Markdown code blocks support large containers while ignoring small copy buttons");
  ok(!GlassPolicy.includeSceneBody(GlassPolicy.USER_BUBBLE,false,false,false) && !GlassPolicy.includeSceneBody(GlassPolicy.CODE_BLOCK,false,false,false),"User bubbles and code blocks stay pure Flow/Wallpaper without SceneBackdrop overhead");
  ok(GlassPolicy.aiThinkingTag("ThinkingPlaceholderMessageContent") && GlassPolicy.aiThinkingTag("ResponseLeadingDotPlaceholderMessageContent") && GlassPolicy.aiThinkingTag("StreamingDotWatch") && GlassPolicy.aiStreamingTextTag("MessageMarkdownContent") && !GlassPolicy.aiThinkingTag("MessageMarkdownContent"),"AI thinking and streaming tags are cleanly separated");
  ok(GlassPolicy.popupMenuItemColor(0xff5d5d5d00000000L)==0xff0d0d0d00000000L && GlassPolicy.popupMenuItemColor(0xffdfdfdf00000000L)==0xffffffff00000000L && GlassPolicy.popupMenuItemColor(0xffba262300000000L)==0xffba262300000000L && GlassPolicy.popupMenuItemColor(16L)==16L,"PopupMenuItem contrast upgrade restores 363 secondary grey to primary ink without touching destructive red or unspecified colors");
  ok(GlassPolicy.waveformTag("ComposerDictationWaveform") && GlassPolicy.waveformTag("RecordingPanelWaveformImpl") && GlassPolicy.waveformTag("AudioAttachmentRecordingPanel") && GlassPolicy.waveformTag("RetainedAudioRecordingPanel") && GlassPolicy.waveformTag("AudioWaveform") && GlassPolicy.waveformTag("LiveWaveform") && GlassPolicy.waveformTag("SearchDictationPanel") && !GlassPolicy.waveformTag("Composer") && !GlassPolicy.waveformTag("ComposerTextField") && !GlassPolicy.waveformTag("ComposerDictationButton"),"Dictation waveform tags are isolated from text inputs and buttons");
  ok(GlassPolicy.kind("SidebarFloatingNewChatButton")==GlassPolicy.MENU,"Floating new chat action");
  ok(GlassPolicy.kind("SidebarAccountButton")==GlassPolicy.MENU,"Sidebar account action");
  ok(GlassPolicy.kind("SidebarFooter")==GlassPolicy.MENU,"Sidebar footer");
  ok(fill(GlassPolicy.MENU,288,804,288,804,0xffffffff),"Screenshot full height drawer surface");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.MENU,328,48,328,48,1,0xff303030,true),"Settings first and last rounded rows");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.MENU,656,96,656,96,2,0xffffffff,true),"Settings shader mask at scaled density");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.MENU,328,48,328,48,1,0xffffffff,false),"Light settings rounded row");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.MENU,328,1,328,48,1,0xffffffff,true),"Preserve settings separators");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.MENU,24,24,24,24,1,0xffffffff,true),"Preserve settings icon paths");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.MENU,328,48,328,48,1,0x22000000,true),"Preserve translucent row press feedback");
  ok(GlassPolicy.panelPathEligible(GlassPolicy.MENU,288,804,288,804,1,0xffffffff,false),"Shaped full height drawer");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.MENU,32,32,32,32,1,0xffffffff,false),"Preserve white vector icon paths");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.MENU,288,804,288,804,1,0x66000000,false),"Preserve shaped dimming scrim");
  ok(!GlassPolicy.panelPathEligible(GlassPolicy.NONE,288,804,288,804,1,0xffffffff,false),"Never restyle untagged content paths");
  ok(GlassPolicy.kind("FlowModeSelectionIndicator")==GlassPolicy.SELECTED_TAB,"Actual moving selection indicator");
  ok(!GlassPolicy.inject("FlowModeSelectionIndicator")&&!GlassPolicy.inject("FlowModeSelectedTab"),"Never inject a static background on the active tab");
  ok(GlassPolicy.selected(GlassPolicy.SELECTED_TAB,84,40,1,0xffe8e8e8,false),"Selected tab independent of near-white theme color");
  ok(GlassPolicy.combine(GlassPolicy.SELECTED_TAB,GlassPolicy.SWITCH)==GlassPolicy.SELECTED_TAB,"Track cannot erase explicit selected marker");
  ok(GlassPolicy.combine(GlassPolicy.SELECTED_TAB,GlassPolicy.EXCLUDE)==GlassPolicy.EXCLUDE,"Selection marker still preserves scrims and handles");
  ok(fill(GlassPolicy.MENU,300,450,300,450,0xffffffff),"Tall secondary menu");
  ok(fill(GlassPolicy.MENU,380,560,380,560,0xffffffff),"Bottom sheet panel");
  ok(!fill(GlassPolicy.EXCLUDE,380,560,380,560,0xff333333),"Preserve dimming scrim");
  ok(!fill(GlassPolicy.MENU,380,560,380,560,0x66000000),"Preserve unlabelled dimming scrim");
  ok(!fill(GlassPolicy.MENU,280,48,280,48,0x22000000),"Preserve menu hover and press feedback");
  ok(GlassPolicy.kind("BottomSheetScaffoldScrimAlpha")==GlassPolicy.EXCLUDE,"Do not classify scrim as menu");
  ok(!GlassPolicy.selected(GlassPolicy.SWITCH,84,40,1,0xffffffff,false),"White hover fill is not the moving indicator");
  ok(!GlassPolicy.selected(GlassPolicy.BUTTON,84,40,1,0xffffffff,false),"Generic buttons do not acquire a static selected fill");
  ok(!GlassPolicy.selected(GlassPolicy.SWITCH,180,44,1,0xffffffff,false),"Do not highlight entire mode track");
  ok(!GlassPolicy.selected(GlassPolicy.BUTTON,48,48,1,0xffffffff,false),"Do not mark circular button as selected");
  ok(GlassPolicy.selected(GlassPolicy.SELECTED_TAB,84,40,1,0xff555560,true),"Dark mode native animated indicator");
  ok(GlassPolicy.suppressBoundaryFade(GlassPolicy.INPUT,false),"Composer fading shadow removed with keyboard hidden as well as visible");
  ok(GlassPolicy.suppressBoundaryFade(GlassPolicy.NONE,true),"Chat-root boundary shadow remains suppressed while scrolling");
  ok(!GlassPolicy.suppressBoundaryFade(GlassPolicy.NONE,false),"Do not affect unrelated pages");
  ok(!GlassPolicy.suppressBoundaryFade(GlassPolicy.MENU,true),"Keep menu fades and scrims");
  ok(!GlassPolicy.suppressBoundaryFade(GlassPolicy.EXCLUDE,true),"Keep excluded scrims");
  ok(GlassPolicy.settingsTag("YouScreen"),"Settings profile header scope");
  ok(GlassPolicy.settingsTag("SettingsSearchBar"),"Settings bottom search scope");
  ok(GlassPolicy.settingsTag("GeneralSettingsScreen"),"Settings child page scope");
  ok(!GlassPolicy.settingsTag("TopAppBar")&&!GlassPolicy.settingsTag("SidebarContent"),"Generic header and sidebar are not settings");
  ok(!GlassPolicy.settingsTag(null),"Missing scope remains unrelated");
  for(int w=64;w<=140;w++){
   ok(fill(GlassPolicy.SELECTED_TAB,w,36,w,36,0xffffffff),"Animation intermediate width "+w);
   ok(GlassPolicy.selected(GlassPolicy.SELECTED_TAB,w,36,1,0xffffffff,false),"Keep selected material throughout interpolation "+w);
  }
  System.out.println("PASS: screenshot control geometry, tab selection, glyph/cursor exclusion and tag targeting");
 }
}
