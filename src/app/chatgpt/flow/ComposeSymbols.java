package app.chatgpt.flow;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Compose names and call signatures for supported ChatGPT builds. */
public final class ComposeSymbols {
    public static final int[] SUPPORTED_BUILDS = {
            2630709, 2630717, 2630718,
            2631421, 2631424, 2631428, 2631431, 2631432,
            2632100, 2632116, 2632128, 2632129,
            2632815,
            2633521,
            2634224,
            2634919,
            2634921,
            2635606,
            2636300
    };
    static final int BUILD_WITH_SHARED_GRADIENT = 2631421;

    public static boolean isSupportedBuild(long versionCode) {
        for (int b : SUPPORTED_BUILDS) {
            if (b == versionCode) return true;
        }
        return false;
    }
    private static final Map<String, String> BUILD_2630717 = aliases(
            "g5i0 u2i0", "a1q c0q", "k771 r971", "pib0 lhb0", "akf kjf", "yjf jjf",
            "f5i0 t2i0", "b600 y400", "wjf hjf", "ec60 x960", "qwj0 guj0",
            "ew2 dw2", "sw2 rw2", "y6x v6x", "p550 e350", "vox0 rqx0",
            "x3t0 i5t0", "isv0 tbx0", "mut cut", "cja0 x5w", "cja0#x x5w#h",
            "o500 m400", "io.sentry.compose.e io.sentry.compose.d",
            "bl7#F kga0#E", "bl7#q vla0#i", "kha0#a0 rp41#U",
            "qwj0#e1 guj0#d1", "androidx.compose.ui.node.LayoutNode.N1 P1",
            "qod1 o2e1", "xwa jxa", "t0u f0u", "tzt hzt", "yd01 dg01",
            "tpb0 nob0", "ijn0 jkn0", "j3c1 z5c1", "nst xrt", "dt51 kv51",
            "lqf0 bia0", "ppe jbv", "grf1#e fvf1#h", "x6z0 h9z0",
            "bu00 ms00", "au00 ls00", "au00#W0 ls00#X0",
            "vb6 gc6", "p5y0 n7y0", "r5y0 p7y0",
            "nje#d ij70#a", "z9q y8q", "a181#H cwq#b", "sz2#l g1q#x",
            "kff0 ydf0", "yau tau", "nt51 uv51", "ot51 vv51", "pt51 wv51",
            "h3w0#a gex0#b", "xa01 dd01", "kfi0 xci0", "nei0 eci0",
            "aq00#h bia0#n", "fy91#f r7u#d", "nbf1 cif1", "nqe1 tve1", "vof1#b qsf1#p",
            "umt0#m eo2#A", "umt0#n eo2#B");

    private static final Map<String, String> BUILD_2630718 = aliases(
            "g5i0 i2i0", "a1q a0q", "k771 aa71", "pib0 rgb0", "akf djf", "yjf cjf",
            "f5i0 h2i0", "b600 u400", "wjf ajf", "ec60 k960", "qwj0 jtj0",
            "ol2 il2", "ew2 rv2", "sw2 ew2", "y6x k6x", "p550 y250", "vox0 vpx0",
            "x3t0 h5t0", "isv0#a fo00#k", "mut wtt", "cja0#x p4t#w",
            "o500 h400", "io.sentry.compose.e io.sentry.compose.d",
            "bl7#F q381#j0", "bl7#q t1g#p", "kha0#a0 yso#u0",
            "qwj0#e1 jtj0#d1", "androidx.compose.ui.node.LayoutNode.N1 P1",
            "qod1#f d3e1#h", "qod1#d d3e1#f", "xwa wwa",
            "t0u b0u", "tzt dzt", "yd01 eg01", "tpb0 snb0", "ijn0 xjn0", "j3c1 r5c1",
            "nst urt", "dt51 hw51", "lqf0#J fo00#w", "ppe pu1", "grf1#e jwf1#a", "x6z0 y7z0",
            "bu00 ks00", "au00 js00", "au00#W0 js00#X0",
            "vb6 ob6", "p5y0 b6y0", "r5y0 d6y0",
            "nje#d mbd1#b", "z9q q8q", "a181#H jq41#d", "sz2#l i9x0#x",
            "kff0 fdf0", "yau mau", "nt51 rw51", "ot51 sw51", "pt51 tw51",
            "h3w0#a kaz0#b", "xa01 yc01", "kfi0 fci0", "nei0 kbi0",
            "aq00#h jot0#e", "fy91#f q381#d", "nbf1#c ajf1#a", "nqe1 qve1",
            "vof1#b zsf1#c", "umt0#m z8e0#z", "umt0#n z8e0#A");

    private static final Map<String, String> BUILD_2631421 = aliases(
            "g5i0 tvj0", "a1q hwq", "k771 zy91", "pib0 r2d0", "akf iyf", "yjf gyf",
            "f5i0 svj0", "b600 se10", "wjf eyf", "ec60 bl70", "qwj0 bol0",
            "ol2 mt2", "ol2#s mt2#r", "ew2 t43", "sw2 f53", "y6x mdy", "p550 xd60", "vox0 lb01",
            "x3t0#c mv70#K", "isv0#a bz10#l", "mut#f fvu#g", "cja0#x mnp#t", "o500 ge10",
            "io.sentry.compose.e io.sentry.compose.d", "bl7#F l701#v", "kha0#a0 q6b#T",
            "qwj0#e1 bol0#d1", "androidx.compose.ui.node.LayoutNode.N1 R1",
            "qod1#f aii1#d", "qod1#d aii1#b", "xwa x4b",
            "t0u q1v", "yd01 q231", "tpb0 r9d0", "ijn0 eop0", "j3c1 d0f1",
            "nst itu", "dt51 zk81", "lqf0#J c901#F", "grf1#e ubi1#d", "x6z0 vu11",
            "bu00 g320", "au00 f320", "vb6#z ggk#x", "p5y0 xs01", "r5y0 zs01",
            "sz2#l r9a#f", "yau dcv", "nt51 il81", "ot51 jl81",
            "xa01#f h031#e", "kfi0 b7k0", "nei0 g6k0", "aq00#h t761#d", "fy91#f mm11#e",
            "nbf1#c f9h1#f", "nqe1 gxh1", "vof1#b q6i1#h");

    private static final Map<String, String> BUILD_2631424 = aliases(
            "g5i0 jwj0", "a1q ivq", "k771 p0a1", "pib0 t3d0", "akf mxf", "yjf kxf",
            "f5i0 iwj0", "b600 gd10", "wjf ixf", "ec60 kk70", "qwj0 hpl0",
            "ol2 mt2", "ol2#s mt2#r", "ew2 u43", "sw2 h53", "y6x lby", "p550 tc60", "vox0 eb01",
            "x3t0#c hrw0#w", "isv0#a emp#f", "mut#f fuu#g", "cja0#x h701#p", "o500 vc10",
            "io.sentry.compose.e io.sentry.compose.d", "bl7#F sza1#u", "kha0#a0 y6b#a0",
            "qwj0#e1 hpl0#d1", "androidx.compose.ui.node.LayoutNode.N1 R1",
            "qod1#f hli1#h", "qod1#d hli1#f", "xwa g5b", "ewj0 uwj0", "p4b z4b",
            "t0u i0v", "yd01 u131", "tpb0 sad0", "ijn0 opp0", "j3c1 l2f1",
            "nst hsu", "dt51 nm81", "lqf0#J mm91#q0", "grf1#e yfi1#a", "x6z0 iu11",
            "bu00 d220", "au00 c220", "au00#W0 c220#X0", "vb6#z ndg#w", "p5y0 ls01", "r5y0 ns01",
            "sz2#l fnj0#c", "yau yav", "nt51 wm81", "ot51 xm81", "xa01#f iz21#e",
            "kfi0 w7k0", "nei0 a7k0", "nbf1#c bfh1#b",
            "v0v lzu", "wnd0 zs11", "g780 dcw", "yz6 zod0", "zsa0 dta0", "om50 ml50", "c1c0#o yu70#k");

    private static final Map<String, String> BUILD_2631428 = aliases(
            "g5i0 dvj0", "a1q mvq", "k771 h1a1", "pib0 a3d0", "akf qxf", "yjf oxf",
            "f5i0 cvj0", "b600 sc10", "wjf mxf", "ec60 uj70", "qwj0 vnl0",
            "ol2 ct2", "ol2#s ct2#r", "ew2 m43", "sw2 z43", "y6x hby", "p550 fc60", "vox0 lb01",
            "x3t0#c fn91#L", "isv0#a rwa1#w", "mut#f auu#g", "cja0#x lg71#r", "o500 hc10",
            "io.sentry.compose.e io.sentry.compose.d", "bl7#F nrw0#w", "kha0#a0 o8b1#k0",
            "qwj0#e1 vnl0#d1", "androidx.compose.ui.node.LayoutNode.N1 R1",
            "qod1#f mmi1#c", "qod1#d mmi1#a", "xwa r5b", "ewj0 ovj0", "p4b i5b",
            "t0u b0v", "yd01 i331", "tpb0 aad0", "ijn0 kop0", "j3c1 t4f1",
            "nst esu", "dt51 fn81", "lqf0#J o8b1#S", "grf1#e fei1#b", "x6z0 rv11",
            "bu00 q120", "au00 p120", "au00#W0 p120#X0", "vb6#z ndg#w", "p5y0 bt01", "r5y0 dt01",
            "sz2#l xwq#f", "yau oav", "nt51 on81", "ot51 pn81", "xa01#f u031#e",
            "kfi0 m6k0", "nei0 p5k0", "fy91#f rwa1#c", "nbf1#c u6h1#a",
            "v0v gzu", "wnd0 mu11", "g780 cbd0", "yz6#invoke q8g1#I",
            "zsa0 psa0", "om50 wk50", "c1c0#o fn91#r");

    private static final Map<String, String> BUILD_2631431 = aliases(
            "g5i0 yuj0", "a1q qvq", "k771 i1a1", "pib0 o1d0", "akf kxf", "yjf ixf",
            "f5i0 xuj0", "b600 id10", "wjf gxf", "ec60 hj70", "qwj0 rnl0",
            "ol2 et2", "ol2#s et2#r", "ew2 n43", "sw2 z43", "y6x gcy", "p550 ec60", "vox0 pc01",
            "x3t0#c qvc1#B", "isv0#a d0b1#k", "mut#f cvu#g", "cja0#x y1w0#a0", "o500 wc10",
            "io.sentry.compose.e io.sentry.compose.d", "bl7#F sy80#x", "kha0#a0 hf71#V",
            "qwj0#e1 rnl0#d1", "androidx.compose.ui.node.LayoutNode.N1 R1",
            "qod1#f jmi1#h", "qod1#d jmi1#f", "xwa p3b", "ewj0 kvj0", "p4b j3b",
            "t0u p1v", "yd01 c331", "tpb0 l8d0", "ijn0 znp0", "j3c1 w2f1",
            "nst etu", "dt51 bm81", "lqf0#J ga01#t", "grf1#e qhi1#c", "x6z0 nv11",
            "bu00 v120", "au00 u120", "au00#W0 u120#W0", "vb6#z mfk#x", "p5y0 tt01", "r5y0 vt01",
            "sz2#l wwq#c", "yau zbv", "nt51 km81", "ot51 lm81", "xa01#f q031#e",
            "kfi0 i6k0", "nei0 p5k0", "nbf1#c qgh1#k",
            "v0v t0v", "wnd0 rrl", "g780 xpf", "yz6#invoke zt31#I",
            "zsa0 csa0", "om50 cl50", "c1c0#o b5b#v");

    private static final Map<String, String> BUILD_2631432 = aliases(
            "g5i0 j0k0", "a1q pyq", "k771 j9a1", "pib0 c7d0", "akf o0g", "yjf m0g",
            "f5i0 i0k0", "b600 wf10", "wjf k0g", "ec60 ro70", "qwj0 dtl0",
            "ol2 kt2", "ol2#s kt2#r", "ew2 p43", "sw2 c53", "y6x mey", "p550 gh60", "vox0 bi01",
            "x3t0#c dg61#B", "isv0#a qm71#i", "mut#f gxu#g", "cja0#x qm71#x", "o500 lf10",
            "io.sentry.compose.e io.sentry.compose.d", "bl7#F hsk0#x", "kha0#a0 t4b1#V",
            "qwj0#e1 dtl0#d1", "androidx.compose.ui.node.LayoutNode.N1 R1",
            "qod1#f zti1#c", "qod1#d zti1#a", "xwa r6b", "ewj0 u0k0", "p4b k6b",
            "t0u h3v", "yd01 f931", "tpb0 ged0", "ijn0 vtp0", "j3c1 ncf1",
            "nst hvu", "dt51 ct81", "lqf0#J sgb1#W", "grf1#e nli1#c", "x6z0 i121",
            "bu00 m520", "au00 l520", "au00#W0 l520#X0", "vb6#z qgg#w", "p5y0 oz01", "r5y0 qz01",
            "sz2#l zzq#q", "yau tdv", "nt51 lt81", "ot51 mt81", "xa01#f r631#e",
            "kfi0 mbk0", "nei0 sak0", "nbf1#c pdh1#b",
            "v0v m2v", "wnd0 usu0", "g780 b41", "yz6#invoke vfg1#I",
            "zsa0 zwa0", "om50 dq50", "c1c0#o qm71#o");

    private static final Map<String, String> BUILD_2632100 = aliases(
            "g5i0 dtn0", "g5i0#C dtn0#A", "a1q jlr", "k771 n4c1", "pib0 nvg0",
            "akf w7g", "yjf v7g", "f5i0 ctn0", "b600 h150", "wjf t7g",
            "ec60 uab0", "qwj0 bnp0", "qwj0#R bnp0#Q", "ol2 sv2", "ol2#s sv2#q", "ol2#o sv2#n",
            "ew2 o63", "sw2 c73", "y6x q7z", "p550 y3a0", "vox0 pc21",
            "x3t0#c qtf0#v", "isv0#a jx11#a", "mut#f nov#g", "cja0#x ytp#K", "o500 w050",
            "bl7#F kf81#F", "kha0#a0 z5d1#y0", "qwj0#e1 bnp0#c1", "androidx.compose.ui.node.LayoutNode.N1 R1", "qod1#f v0l1#f",
            "qod1#d ptn0#invoke", "xwa hcb", "ewj0 qtn0", "p4b wbb", "t0u vuv",
            "t0u#l vuv#m", "yd01 f751", "tpb0 j2h0", "ijn0 tcr0", "j3c1 kfh1",
            "nst pmv", "dt51 uqa1", "lqf0#J orx#A", "grf1#e bzj1#i", "x6z0 xx31",
            "bu00 sp50", "au00 rp50", "au00#W0 rp50#W0", "au00#w1 rp50#v1", "vb6#z eog#v",
            "p5y0 gv21", "r5y0 iv21", "sz2#l rqj1#g", "yau i5w", "nt51 dra1",
            "ot51 era1", "xa01#f s451#f", "kfi0 w4o0", "fy91#f lvx0#f", "nbf1#c ouk1#b",
            "v0v auv", "wnd0 if60", "g780 r51", "yz6#invoke t1z#I", "zsa0 ole0",
            "om50 qc90", "c1c0#o mqj0#l");

    private static final Map<String, String> BUILD_2632116 = aliases(
            "g5i0 ayn0", "g5i0#C ayn0#A", "a1q lrr", "k771 tac1", "pib0 y0h0",
            "akf y8g", "yjf x8g", "f5i0 zxn0", "b600 p850", "wjf v8g",
            "ec60 ahb0", "qwj0 vrp0", "qwj0#R vrp0#Q", "ol2 dw2", "ol2#s dw2#q",
            "ol2#o dw2#n", "ew2 h73", "sw2 v73", "y6x jdz", "p550 daa0",
            "vox0 mh21", "x3t0#c dqo0#A", "isv0#a zj01#h", "mut#f uuv#g", "cja0#x jsi1#o",
            "o500 f850", "bl7#F r5o0#E", "kha0#a0 owb1#f0", "qwj0#e1 vrp0#c1", "androidx.compose.ui.node.LayoutNode.N1 I1",
            "qod1#f n8l1#d", "qod1#d pyn0#invoke", "xwa ocb", "ewj0 qyn0", "p4b ecb",
            "t0u a1w", "t0u#l a1w#m", "yd01 jc51", "tpb0 a8h0", "ijn0 bir0",
            "j3c1 elh1", "nst htv", "dt51 dxa1", "lqf0#J iy7#k0", "grf1#e sbk1#l",
            "x6z0 w241", "bu00 ax50", "au00 zw50", "au00#W0 zw50#W0", "au00#w1 zw50#v1",
            "vb6#z npg#w", "p5y0 zz21", "r5y0 c031", "sz2#l mg1#f", "yau obw",
            "nt51 mxa1", "ot51 nxa1", "xa01#f s951#f", "kfi0 v9o0", "fy91#f jd21#a",
            "nbf1#c i2l1#a", "v0v a0w", "wnd0 dm60", "yz6#invoke gjd1#J", "zsa0 ire0",
            "om50 wi90", "c1c0#o ks91#l", "xx91 m4a1", "g780 ivn");

    private static final Map<String, String> BUILD_2632128 = aliases(
            "g5i0 r0o0", "g5i0#C r0o0#A", "a1q rqr", "k771 mec1", "pib0 x3h0",
            "akf s9g", "yjf r9g", "f5i0 q0o0", "b600 o850", "wjf p9g",
            "ec60 dib0", "qwj0 zup0", "qwj0#R zup0#Q", "ol2 mv2", "ol2#s mv2#q",
            "ol2#o mv2#n", "ew2 l63", "sw2 a73", "y6x sdz", "p550 oba0",
            "vox0 xl21", "x3t0#c m9j1#t", "isv0#a fss#h", "mut#f nuv#g", "cja0#x ix7#s",
            "o500 d850", "bl7#F bq81#Q", "kha0#a0 ix7#J", "qwj0#e1 zup0#c1", "androidx.compose.ui.node.LayoutNode.N1 Q1",
            "qod1#f hdl1#g", "qod1#d e1o0#invoke", "xwa acb", "ewj0 f1o0", "p4b qbb",
            "t0u g1w", "t0u#l g1w#m", "yd01 fh51", "tpb0 wah0", "ijn0 qkr0",
            "j3c1 cph1", "dt51 a1b1", "lqf0#J fss#N", "grf1#e akk1#c", "x6z0 b741",
            "bu00 jx50", "au00 ix50", "au00#W0 ix50#W0", "au00#w1 ix50#v1", "vb6#z bqg#v",
            "p5y0 m431", "r5y0 o431", "sz2#l p0k1#q", "yau xbw", "nt51 j1b1",
            "ot51 k1b1", "xa01#f wd51#f", "kfi0 ico0", "fy91#f nad1#b", "nbf1#c i6l1#b",
            "v0v b0w", "wnd0 nx30", "yz6#invoke t41#I", "zsa0 ate0", "om50 ek90",
            "c1c0#o bq81#s", "xx91 o8a1", "io.sentry.compose.e io.sentry.compose.d", "nst usv", "g780 bxb");

    private static final Map<String, String> BUILD_2632129 = aliases(
            "g5i0 pyn0", "g5i0#C pyn0#A", "a1q nqr", "k771 iec1", "pib0 s2h0",
            "akf n9g", "yjf m9g", "f5i0 oyn0", "b600 q850", "wjf k9g",
            "ec60 thb0", "qwj0 xsp0", "qwj0#R xsp0#Q", "ol2 jv2", "ol2#s jv2#q",
            "ol2#o jv2#n", "ew2 i63", "sw2 x63", "y6x rez", "p550 waa0",
            "vox0 fl21", "x3t0#c e9j1#t", "isv0#a iss#h", "mut#f cvv#g", "cja0#x cx7#s",
            "o500 g850", "bl7#F up81#Q", "kha0#a0 cx7#J", "qwj0#e1 xsp0#c1", "androidx.compose.ui.node.LayoutNode.N1 Q1",
            "qod1#f ddl1#d", "qod1#d dzn0#invoke", "xwa jbb", "ewj0 ezn0", "p4b zab",
            "t0u e2w", "t0u#l e2w#m", "yd01 eg51", "tpb0 u9h0", "ijn0 bjr0",
            "j3c1 yoh1", "dt51 r0b1", "lqf0#J iss#N", "grf1#e dkk1#b", "x6z0 s541",
            "bu00 kx50", "au00 jx50", "au00#W0 jx50#V0", "au00#w1 jx50#v1", "vb6#z ypg#v",
            "p5y0 x331", "r5y0 z331", "sz2#l csr#t", "yau pcw", "nt51 a1b1",
            "ot51 b1b1", "xa01#f tc51#f", "kfi0 kao0", "fy91#f aad1#b", "nbf1#c f6l1#b",
            "v0v x0w", "wnd0 fy30", "yz6#invoke mjq#I", "zsa0 jse0", "om50 dk90",
            "c1c0#o up81#s", "xx91 j8a1", "io.sentry.compose.e io.sentry.compose.d", "nst jtv", "g780 otu0");

    private static final Map<String, String> BUILD_2632815 = aliases(
            "g5i0 dep0", "g5i0#C dep0#A", "a1q j7s", "k771 xbe1", "pib0 rai0",
            "akf ehg", "yjf dhg", "f5i0 cep0", "b600 j660", "wjf bhg",
            "ec60 bgc0", "qwj0 c9r0", "qwj0#R c9r0#Q", "ol2 c03", "ol2#s c03#q",
            "ol2#o c03#n", "ew2 gb3", "sw2 tb3", "y6x yyz", "p550 c7b0",
            "vox0 ab41", "x3t0#c nb21#q0", "isv0#a hsb1#n", "mut#f dfw#g", "cja0#x u7f1#u",
            "o500 y560", "bl7#F lah1#L", "kha0#a0 imv#U", "qwj0#e1 c9r0#c1", "androidx.compose.ui.node.LayoutNode.N1 K1", "androidx.compose.ui.node.LayoutNode.o p",
            "qod1#f dnn1#d", "qod1#d j4m#invoke", "xwa zcb", "ewj0 rep0", "p4b glu0",
            "t0u rlw", "t0u#l rlw#m", "yd01 q871", "tpb0 mhi0", "ijn0 o1t0",
            "j3c1 aoj1", "dt51 lyc1", "lqf0#J txg#y", "grf1#e c9n1#b", "x6z0 ax51",
            "bu00 vu60", "au00 uu60", "au00#W0 uu60#W0", "au00#w1 uu60#v1", "vb6#z opg#x",
            "p5y0 it41", "r5y0 kt41", "sz2#l ofd0#j", "yau uvw", "nt51 uyc1",
            "ot51 vyc1", "xa01#f c571#f", "kfi0 hqp0", "fy91#f usw#d", "nbf1#c ren1#d",
            "v0v rkw", "zsa0 lzf0", "om50 xea0", "c1c0#o j0e0#u", "xx91 o4c1",
            "io.sentry.compose.e io.sentry.compose.d", "nst odw", "g780#invoke t52#invoke", "yz6#invoke luk1#h", "wnd0 x2o0");

    private static final Map<String, String> BUILD_2633521 = aliases(
            "g5i0 tgp0", "g5i0#C tgp0#B", "a1q p8s", "k771 soe1", "pib0 nci0",
            "akf xfg", "yjf vfg", "f5i0 sgp0", "b600 pe60", "wjf tfg",
            "ec60 lmc0", "qwj0 androidx.compose.ui.node.NodeCoordinator",
            "qwj0#R androidx.compose.ui.node.NodeCoordinator#T",
            "qwj0#e1 androidx.compose.ui.node.NodeCoordinator#j1",
            "qwj0#a1 androidx.compose.ui.node.NodeCoordinator#i1",
            "qwj0.W1 X1",
            "ol2 ly2", "ol2#s ly2#q", "ol2#o ly2#n",
            "ew2 w93", "sw2 ha3", "y6x b200", "p550 zdb0",
            "vox0 up41", "x3t0#c owg#D", "isv0#a knl1#e", "mut#f vhw#f", "cja0#x v461#x",
            "o500 fe60", "bl7#F knl1#A", "kha0#a0 egq#X",
            "androidx.compose.ui.node.LayoutNode.N1 L1", "androidx.compose.ui.node.LayoutNode.o p",
            "qod1#f wvn1#f", "qod1#d bif0#invoke", "xwa gbb", "ewj0 ehp0", "p4b wab",
            "t0u gow", "t0u#l gow#m", "yd01 xn71", "tpb0 zii0", "ijn0 q4t0",
            "j3c1 v0k1", "dt51 acd1", "lqf0#J fak1#y", "grf1#e xjn1#d", "x6z0 dd61",
            "bu00 z270", "au00 y270", "au00#W0 y270#W0", "au00#w1 y270#w1", "vb6#z fp6#B",
            "p5y0 m951", "r5y0 o951", "nbf1#c ntn1#a",
            "v0v fnw", "zsa0 f6g0", "om50 ama0", "c1c0#o egq#i", "xx91 mic1",
            "io.sentry.compose.e io.sentry.compose.d", "nst dgw",
            "g780#invoke ul61#invoke", "yz6#invoke s7l1#h", "wnd0 pex",
            "cim0#d pkm0#d", "bf71 hu71", "h0u u2u", "ob60 qj60",
            "dgc0 nmc0", "dgc0#t nmc0#u", "egc0 omc0",
            "base_scaffold#b j3a#b",
            "sidebar_sel#g rov#x", "sidebar_sel_caller#e amy#i");

    private static final Map<String, String> BUILD_2634224 = aliases(
            "g5i0 y3o0", "g5i0#C y3o0#A", "a1q baq", "k771 l7e1", "pib0 ptg0",
            "akf yhg", "yjf xhg", "f5i0 x3o0", "b600 wp40", "wjf vhg",
            "ec60 j0b0", "qwj0 androidx.compose.ui.node.NodeCoordinator",
            "qwj0#R androidx.compose.ui.node.NodeCoordinator#S",
            "qwj0#e1 androidx.compose.ui.node.NodeCoordinator#j1",
            "qwj0#a1 androidx.compose.ui.node.NodeCoordinator#i1",
            "qwj0.W1 Z1",
            "ol2 vz2", "ol2#s vz2#q", "ol2#o vz2#n",
            "ew2 ka3", "sw2 xa3", "y6x u8y", "p550 br90",
            "vox0 zx31", "x3t0#c yea1#y", "isv0#a ggf1#i", "mut#f alu#g", "cja0#x u8l1#x",
            "o500 kp40", "bl7#F i0z0#m", "kha0#a0 r3f1#L",
            "androidx.compose.ui.node.LayoutNode.N1 N1", "androidx.compose.ui.node.LayoutNode.o p",
            "t0u asu", "t0u#l asu#n", "yd01 xx61", "tpb0 b0h0", "ijn0 jur0",
            "j3c1 nlj1", "dt51 ntc1", "lqf0#J vvc#N", "grf1#e x3n1#d", "x6z0 bm51",
            "bu00 pe50", "au00 oe50", "au00#W0 oe50#V0", "au00#w1 oe50#w1", "vb6#z br6#B",
            "p5y0 ci41", "r5y0 ei41", "nbf1#c bcn1#g",
            "v0v pqu", "zsa0 coe0", "om50 my80", "c1c0#o tt31#t", "xx91 pzb1",
            "io.sentry.compose.e io.sentry.compose.d", "nst mju",
            "g780#invoke b72#invoke", "yz6#invoke usk1#h", "wnd0 gda",
            "cim0#d u5l0#b", "bf71 a571", "bf71#W0 a571#V0",
            "h0u u3s", "h0u#W0 u3s#V0", "ob60 tu40",
            "dgc0 l0b0", "dgc0#t l0b0#t", "egc0 m0b0",
            "base_scaffold#b q0a#b", "tabbar_pill_elem umu0",
            "sidebar_sel#g hv61#g", "sidebar_sel_caller#e tw61#e");

    private static final Map<String, String> BUILD_2634919 = aliases(
            "g5i0 s4q0", "g5i0#C s4q0#B", "a1q fwq", "k771 vbh1", "pib0 nki0",
            "akf h3h", "yjf f3h", "f5i0 r4q0", "b600 xt50", "wjf d3h",
            "ec60 acc0", "qwj0 f1s0",
            "qwj0#R f1s0#U",
            "qwj0#e1 f1s0#j1",
            "qwj0#a1 f1s0#h1",
            "qwj0.W1 X1",
            "ol2 d33", "ol2#s d33#q", "ol2#o d33#n",
            "ew2 od3", "sw2 be3", "y6x h2z", "p550 m1b0",
            "vox0 ut61", "vox0_impl wri0", "edge_enum ej60",
            "x3t0#c nxx#y", "isv0#a rbd#u", "mut#f thr#f", "cja0#x d1g#l",
            "o500 nt50", "bl7#F m981#u", "kha0#a0 e9n1#p0",
            "androidx.compose.ui.node.LayoutNode.N1 M1",
            "androidx.compose.ui.node.LayoutNode.o p",
            "androidx.compose.ui.node.LayoutNode#F androidx.compose.ui.node.LayoutNode#w",
            "t0u hiv", "t0u#l hiv#p", "yd01 cv91", "tpb0 fri0", "ijn0 yxt0",
            "j3c1 qym1", "dt51 n9v", "lqf0#J hzr#y", "grf1#e jqq1#c", "x6z0 si81",
            "bu00 gj60", "au00 fj60", "au00#W0 fj60#Y0", "au00#w1 fj60#x1", "vb6#z yht0#v",
            "p5y0 gf71", "r5y0 if71", "nbf1#c dtq1#c",
            "v0v ygv", "zsa0 lag0", "om50 qou0", "c1c0#o sox#n", "xx91 q3f1",
            "nst o9v",
            "g780#invoke co1#invoke", "yz6#invoke c6o1#k", "wnd0 gur0",
            "cim0#d ezm0#b", "bf71 xcb", "bf71#W0 xcb#Y0",
            "h0u xqs", "h0u#W0 xqs#Y0", "ob60 bz50", "ob60_alt dl81",
            "dgc0 ccc0", "dgc0#m ccc0#n", "dgc0#o ccc0#p", "dgc0#p ccc0#q", "dgc0#t ccc0#v",
            "egc0 dcc0",
            "base_scaffold#b v8a#b", "tabbar_pill_elem usw0",
            "sidebar_sel#g qs91#g", "sidebar_sel_caller#e bqv#i");

    private static final Map<String, String> BUILD_2634921 = aliases(
            "g5i0 a3q0", "g5i0#C a3q0#B", "a1q swq", "k771 eah1", "pib0 qji0",
            "akf q3h", "yjf p3h", "f5i0 z2q0", "b600 gu50", "wjf n3h",
            "ec60 pcc0", "qwj0 gzr0",
            "qwj0#R gzr0#U",
            "qwj0#e1 gzr0#j1",
            "qwj0#a1 gzr0#h1",
            "qwj0.W1 Y1",
            "ol2 e33", "ol2#s e33#q", "ol2#o e33#n",
            "ew2 pd3", "sw2 ce3", "y6x c4z", "p550 u2b0",
            "vox0 us61", "vox0_impl yqi0", "edge_enum oj60",
            "x3t0#c umh0#G", "isv0#a xzr#j", "mut#f pcv#g", "cja0#x dmo1#m",
            "o500 vt50", "bl7#F ykh#E", "kha0#a0 mkh0#I",
            "androidx.compose.ui.node.LayoutNode.N1 N1",
            "androidx.compose.ui.node.LayoutNode.o p",
            "androidx.compose.ui.node.LayoutNode#F androidx.compose.ui.node.LayoutNode#w",
            "t0u qjv", "t0u#l qjv#p", "yd01 ht91", "tpb0 iqi0", "ijn0 bwt0",
            "j3c1 ewm1", "dt51 zav", "lqf0#J nbd#G", "grf1#e bqq1#b", "x6z0 yg81",
            "bu00 qj60", "au00 pj60", "au00#W0 pj60#Y0", "au00#w1 pj60#x1", "vb6#z ast0#u",
            "p5y0 ce71", "r5y0 de71", "nbf1#c xrq1#a",
            "v0v jiv", "zsa0 lag0", "om50 rmu0", "c1c0#o kwg1#g", "xx91 s1f1",
            "nst abv",
            "g780#invoke t32#invoke", "yz6#invoke z3o1#k", "wnd0 vss",
            "cim0#d uwm0#b", "bf71 lj60", "bf71#W0 lj60#Y0",
            "h0u bss", "h0u#W0 bss#Y0", "ob60 qz50", "ob60_alt lj81",
            "dgc0 rcc0", "dgc0#m rcc0#n", "dgc0#o rcc0#p", "dgc0#p rcc0#q", "dgc0#t rcc0#u",
            "egc0 scc0",
            "base_scaffold#b l9a#b", "tabbar_pill_elem wqw0",
            "sidebar_sel#g sq91#g", "sidebar_sel_caller#e v9w#n");

    private static final Map<String, String> BUILD_2635606 = aliases(
            "g5i0 h8r0", "g5i0#C h8r0#B", "a1q fgr", "k771 kvi1", "pib0 vmj0",
            "akf rhh", "yjf qhh", "f5i0 g8r0", "b600 cn60", "wjf ohh",
            "ec60 g5d0", "qwj0 l4t0",
            "qwj0#R l4t0#U",
            "qwj0#e1 l4t0#k1",
            "qwj0#a1 l4t0#j1",
            "qwj0.W1 Z1",
            "ol2 r83", "ol2#s r83#q", "ol2#o r83#n",
            "ew2 zi3", "sw2 kj3", "y6x zrz", "p550 mub0",
            "vox0 z681", "vox0_impl euj0", "edge_enum pc70",
            "x3t0#c p281#J", "isv0#a f481#e", "mut#f dyv#g", "cja0#x vrb#n",
            "o500 sm60", "bl7#F lks#H", "kha0#a0 opi0#f0",
            "androidx.compose.ui.node.LayoutNode.N1 O1",
            "androidx.compose.ui.node.LayoutNode.o p",
            "androidx.compose.ui.node.LayoutNode#F androidx.compose.ui.node.LayoutNode#w",
            "t0u r5w", "t0u#l r5w#q", "yd01 v8b1", "tpb0 otj0", "ijn0 zuu0",
            "j3c1 dio1", "dt51 qwv", "lqf0#J hdw#F", "grf1#e whs1#a", "x6z0 av91",
            "bu00 rc70", "au00 qc70", "au00#W0 qc70#Y0", "au00#w1 qc70#x1", "vb6#z x9i0#y",
            "p5y0 gs81", "r5y0 is81", "nbf1#c zhs1#a",
            "v0v a4w", "zsa0 pch0", "om50 vpv0", "c1c0#o sti0#n", "xx91 flg1",
            "nst rwv",
            "g780#invoke kne#invoke", "yz6#invoke bqp1#k", "wnd0 p9o",
            "cim0#d g1o0#b", "bf71 mc70", "bf71#W0 mc70#Y0",
            "h0u sct", "h0u#W0 sct#Y0", "ob60 ms60", "ob60_alt kx91",
            "dgc0 j5d0", "dgc0#m j5d0#n", "dgc0#o j5d0#p", "dgc0#p j5d0#q", "dgc0#t j5d0#u",
            "egc0 k5d0",
            "base_scaffold#b yga#b", "tabbar_pill_elem atx0",
            "sidebar_sel#g b6b1#g", "sidebar_sel_caller#e qsj1#f");

    private static final Map<String, String> BUILD_2636300 = aliases(
            "g5i0 cwr0", "g5i0#C cwr0#A", "a1q ior", "k771 snj1", "pib0 h3k0",
            "akf akh", "yjf zjh", "f5i0 bwr0", "b600 v370", "wjf xjh",
            "ec60 old0", "qwj0 kst0",
            "qwj0#R kst0#T",
            "qwj0#e1 kst0#k1",
            "qwj0#a1 kst0#i1",
            "qwj0.W1 a2",
            "ol2 g93", "ol2#s g93#q", "ol2#o g93#n",
            "ew2 wj3", "sw2 ik3", "y6x u300", "p550 tac0",
            "vox0 h091", "vox0_impl sak0", "edge_enum et70",
            "x3t0#c sb3#E", "isv0#a utm1#k", "mut#f oaw#g", "cja0#x sb3#x",
            "o500 k370", "io.sentry.compose.e io.sentry.compose.d",
            "bl7#F qx81#B", "kha0#a0 fhg#c0",
            "androidx.compose.ui.node.LayoutNode f3k0",
            "androidx.compose.ui.node.LayoutNode.N1 P1",
            "androidx.compose.ui.node.LayoutNode.o p",
            "androidx.compose.ui.node.LayoutNode#F f3k0#w",
            "t0u zhw", "t0u#l zhw#q", "yd01 t3c1", "tpb0 dak0", "ijn0 ajv0",
            "j3c1 sfp1", "dt51 x8w", "lqf0#J kts#F", "grf1#e mlt1#c", "x6z0 moa1",
            "bu00 gt70", "bu00#create gt70#d", "bu00#update gt70#i",
            "au00 ft70", "au00#W0 ft70#Z0", "au00#w1 ft70#y1", "vb6#z a3k0#x",
            "p5y0 pl91", "r5y0 rl91", "nbf1#c jkt1#d",
            "v0v sgw", "zsa0 msh0", "om50 zdw0", "c1c0#o jmy#i", "xx91 vfh1",
            "nst y8w",
            "g780#invoke xi3#invoke", "yz6#invoke hnq1#k", "wnd0 cf50",
            "cim0#d ujo0#b", "bf71 bt70", "bf71#W0 bt70#Z0",
            "h0u wlt", "h0u#W0 wlt#Z0", "ob60 y870", "ob60_alt bra1",
            "dgc0 qld0", "dgc0#m qld0#n", "dgc0#o qld0#p", "dgc0#p qld0#q", "dgc0#t qld0#u",
            "egc0 rld0",
            "base_scaffold#b vga#b", "tabbar_pill_elem diy0",
            "sidebar_sel#g f1c1#g", "sidebar_sel_caller#e vsb#g",
            "popup_menu_item#f qmt1#f", "popup_menu_alpha#B0 wv81#B0");

    final int build;
    final boolean autoDiscovered;
    private final ClassLoader loader;
    private final Map<String, String> names;

    private ComposeSymbols(ClassLoader loader, int build, Map<String, String> names) {
        this(loader, build, names, false);
    }

    private ComposeSymbols(ClassLoader loader, int build, Map<String, String> names, boolean autoDiscovered) {
        this.loader = loader;
        this.build = build;
        this.names = names;
        this.autoDiscovered = autoDiscovered;
    }

    boolean isAutoDiscovered() {
        return autoDiscovered;
    }

    static ComposeSymbols select(ClassLoader loader) throws ReflectiveOperationException {
        ComposeSymbols build2636300 = new ComposeSymbols(loader, 2636300, BUILD_2636300);
        if (build2636300.matches()) return build2636300;
        ComposeSymbols build2635606 = new ComposeSymbols(loader, 2635606, BUILD_2635606);
        if (build2635606.matches()) return build2635606;
        ComposeSymbols build2634921 = new ComposeSymbols(loader, 2634921, BUILD_2634921);
        if (build2634921.matches()) return build2634921;
        ComposeSymbols build2634919 = new ComposeSymbols(loader, 2634919, BUILD_2634919);
        if (build2634919.matches()) return build2634919;
        ComposeSymbols build2634224 = new ComposeSymbols(loader, 2634224, BUILD_2634224);
        if (build2634224.matches()) return build2634224;
        ComposeSymbols build2633521 = new ComposeSymbols(loader, 2633521, BUILD_2633521);
        if (build2633521.matches()) return build2633521;
        ComposeSymbols build2632815 = new ComposeSymbols(loader, 2632815, BUILD_2632815);
        if (build2632815.matches()) return build2632815;
        ComposeSymbols build2632129 = new ComposeSymbols(loader, 2632129, BUILD_2632129);
        if (build2632129.matches()) return build2632129;
        ComposeSymbols build2632128 = new ComposeSymbols(loader, 2632128, BUILD_2632128);
        if (build2632128.matches()) return build2632128;
        ComposeSymbols build2632116 = new ComposeSymbols(loader, 2632116, BUILD_2632116);
        if (build2632116.matches()) return build2632116;
        ComposeSymbols build2632100 = new ComposeSymbols(loader, 2632100, BUILD_2632100);
        if (build2632100.matches()) return build2632100;
        ComposeSymbols build2631432 = new ComposeSymbols(loader, 2631432, BUILD_2631432);
        if (build2631432.matches()) return build2631432;
        ComposeSymbols build2631431 = new ComposeSymbols(loader, 2631431, BUILD_2631431);
        if (build2631431.matches()) return build2631431;
        ComposeSymbols build2631428 = new ComposeSymbols(loader, 2631428, BUILD_2631428);
        if (build2631428.matches()) return build2631428;
        ComposeSymbols build2631424 = new ComposeSymbols(loader, 2631424, BUILD_2631424);
        if (build2631424.matches()) return build2631424;
        ComposeSymbols build2631421 = new ComposeSymbols(loader, BUILD_WITH_SHARED_GRADIENT, BUILD_2631421);
        if (build2631421.matches()) return build2631421;
        ComposeSymbols legacy = new ComposeSymbols(loader, 2630709, Collections.emptyMap());
        if (legacy.matches()) return legacy;
        ComposeSymbols build2630717 = new ComposeSymbols(loader, 2630717, BUILD_2630717);
        if (build2630717.matches()) return build2630717;
        ComposeSymbols build2630718 = new ComposeSymbols(loader, 2630718, BUILD_2630718);
        if (build2630718.matches()) return build2630718;
        Map<String, String> discovered = ComposeAutoDiscovery.discover(loader);
        if (discovered != null && !discovered.isEmpty()) {
            return new ComposeSymbols(loader, 0, Collections.unmodifiableMap(discovered), true);
        }
        throw new ClassNotFoundException("No Compose mapping matched builds 2630709..2636300 and auto-discovery failed");
    }

    boolean usesSharedGradient() {
        return build == BUILD_WITH_SHARED_GRADIENT || build == 2631424 || build == 2631428 || build == 2631431 || build == 2631432 || uses321Signatures();
    }

    boolean uses321Signatures() {
        return build == 2632100 || build == 2632116 || build == 2632128 || build == 2632129 || uses328Signatures();
    }

    boolean uses328Signatures() {
        return build == 2632815 || build == 2633521 || build == 2634224 || build == 2634919 || build == 2634921 || build == 2635606 || build == 2636300;
    }

    boolean hasAlias(String owner, String member) {
        return names.containsKey(owner) || names.containsKey(owner + "#" + member);
    }

    private boolean matches() {
        try {
            Class<?> modifier = type("g5i0");
            if (!modifier.isInterface()
                    || !modifier.isAssignableFrom(type("o500"))
                    || modifier.getMethod(methodName("g5i0", "C"), modifier).getReturnType() != modifier) {
                return false;
            }
            // Extra structural guard so relaxed isomorphic version matching stays crash-free.
            Class<?> wrapper = type("ol2");
            Field nativeCanvas = wrapper.getDeclaredField("a");
            return android.graphics.Canvas.class.isAssignableFrom(nativeCanvas.getType());
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(names.getOrDefault(name, name), false, loader);
    }

    Method method(String owner, String name, Class<?>... parameters) throws ReflectiveOperationException {
        String mapped = methodAddress(owner, name);
        int separator = mapped.indexOf('#');
        return type(mapped.substring(0, separator)).getDeclaredMethod(mapped.substring(separator + 1), parameters);
    }

    Class<?> methodOwner(String owner, String name) throws ClassNotFoundException {
        String mapped = methodAddress(owner, name);
        return type(mapped.substring(0, mapped.indexOf('#')));
    }

    String methodName(String owner, String name) {
        String mapped = methodAddress(owner, name);
        return mapped.substring(mapped.indexOf('#') + 1);
    }

    private String methodAddress(String owner, String name) {
        String key = owner + "#" + name;
        return names.getOrDefault(key, key);
    }

    Field field(String owner, String name) throws ReflectiveOperationException {
        Field field = type(owner).getDeclaredField(names.getOrDefault(owner + "." + name, name));
        field.setAccessible(true);
        return field;
    }

    private static Map<String, String> aliases(String... entries) {
        Map<String, String> result = new HashMap<>();
        for (String entry : entries) {
            int split = entry.indexOf(' ');
            result.put(entry.substring(0, split), entry.substring(split + 1));
        }
        return Collections.unmodifiableMap(result);
    }
}
