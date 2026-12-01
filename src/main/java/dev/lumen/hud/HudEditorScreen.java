package dev.lumen.hud;

import dev.lumen.anim.Animation;
import dev.lumen.anim.AnimationManager;
import dev.lumen.anim.Easing;
import dev.lumen.anim.Tween;
import dev.lumen.config.ConfigurationManager;
import dev.lumen.gui.ConfirmDialog;
import dev.lumen.gui.UI;
import dev.lumen.gui.Widgets;
import dev.lumen.gui.component.ButtonComponent;
import dev.lumen.gui.component.ComponentList;
import dev.lumen.gui.component.Components;
import dev.lumen.gui.component.SectionComponent;
import dev.lumen.gui.component.ToggleRow;
import dev.lumen.module.ModuleManager;
import dev.lumen.notify.NotificationManager;
import dev.lumen.render.CustomRenderer;
import dev.lumen.render.IconManager;
import dev.lumen.setting.Setting;
import dev.lumen.theme.ThemeManager;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Live HUD editor: drag elements with snapping guides, resize from the corner handle, toggle elements,
 * edit their colours/fonts in the inspector, and save/load named layouts.
 */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Tween open = new Tween(0.28f, Easing.OUT_CUBIC);
    private boolean closing;

    private HudModule selected, dragging, resizing;
    private float grabX, grabY, resizeX, resizeY;
    private final Map<HudModule, Animation> hover = new IdentityHashMap<>();
    private final Map<HudModule, Animation> rowHover = new IdentityHashMap<>();
    private final Map<HudModule, Animation> rowOn = new IdentityHashMap<>();
    private float guideX = -1, guideY = -1;
    private final Animation guideXA = new Animation(0f, 20f), guideYA = new Animation(0f, 20f);
    private float lastGuideX, lastGuideY;

    // panels
    private static final float LIST_W = 172, INSPECTOR_W = 206, ROW_H = 24, TOOL_H = 30;
    private float listX, listY, listH, listScroll, listContentH;
    private final ComponentList inspector = new ComponentList().gap(5);
    private HudModule inspectorFor;
    private final Animation inspectorAnim = new Animation(0f, 14f);
    private final Animation inspectorScroll = new Animation(0f, 16f);
    private float inspScrollTarget, inspContentH, inspX, inspY, inspH;

    // toolbar
    private final String[] tools = {"Panels", "Layouts", "Reset", "Save", "Done"};
    private final String[] toolIcons = {"eye", "folder", "reset", "save", "check"};
    private boolean panelsHidden;
    private final Animation panelsAnim = new Animation(1f, 14f);
    private final Animation[] toolHover = new Animation[tools.length];
    private final float[] toolX = new float[tools.length], toolW = new float[tools.length];
    private float toolbarX, toolbarY, toolbarW;

    // layouts popover
    private boolean layoutsOpen;
    private final Animation layoutsAnim = new Animation(0f, 16f);
    private List<String> layouts = new ArrayList<>();
    private final List<Animation> layoutHover = new ArrayList<>();
    private float popX, popY, popW = 190, popH;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Lumen HUD Editor"));
        this.parent = parent;
        for (int i = 0; i < toolHover.length; i++) toolHover[i] = new Animation(0f, 18f);
        for (HudModule m : ModuleManager.hud()) {
            hover.put(m, new Animation(0f, 18f));
            rowHover.put(m, new Animation(0f, 18f));
            rowOn.put(m, new Animation(m.enabled() ? 1f : 0f, 15f));
        }
        open.reset(0f);
        open.setDirection(true);
        UI.reset();
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    // =================================================================================================================

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        AnimationManager.frame();
        ThemeManager.update();
        UI.beginFrame();
        float p = open.update();
        float mx = mouseX, my = mouseY;
        float sw = width, sh = height;
        CustomRenderer.begin(ctx);
        CustomRenderer.setAlpha(open.linear());
        drawGrid(sw, sh);

        boolean overUi = overPanels(mx, my) || UI.modal();
        updateDrag(mx, my, sw, sh);

        // elements
        HudModule hovered = overUi || dragging != null || resizing != null ? null : elementAt(mx, my, sw, sh);
        for (HudModule m : ModuleManager.hud()) {
            if (!m.enabled()) continue;
            HudManager.renderModule(m, sw, sh, true);
            drawOutline(m, sw, sh, hovered == m);
        }
        drawGuides(sw, sh);

        float slide = (1 - p) * 14;
        drawToolbar(sw, mx, my, slide);
        float pa = panelsAnim.animate(!panelsHidden);
        if (pa > 0.01f) {
            float prevA = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prevA * pa);
            float hide = (1 - pa) * 40;
            drawElementList(sh, mx, my, slide + hide);
            drawInspector(sw, sh, mx, my, slide - hide);
            CustomRenderer.setAlpha(prevA);
        }
        drawLayouts(mx, my);
        drawHint(sw, sh);
        UI.renderOverlays(0, 0, sw, sh, mx, my);
        CustomRenderer.setAlpha(1f);
        NotificationManager.render(sw, sh);
        CustomRenderer.end();
    }

    private void drawGrid(float sw, float sh) {
        CustomRenderer.rect(0, 0, sw, sh, 0x38000000);
        int line = ColorUtil.withAlpha(0xFFFFFFFF, 0.035f);
        for (float x = 16; x < sw; x += 16) CustomRenderer.rect(x, 0, 0.5f, sh, line);
        for (float y = 16; y < sh; y += 16) CustomRenderer.rect(0, y, sw, 0.5f, line);
        int center = ColorUtil.withAlpha(ThemeManager.accent(), 0.14f);
        CustomRenderer.rect(sw / 2 - 0.25f, 0, 0.5f, sh, center);
        CustomRenderer.rect(0, sh / 2 - 0.25f, sw, 0.5f, center);
    }

    private void drawOutline(HudModule m, float sw, float sh, boolean isHover) {
        float x = m.screenX(sw), y = m.screenY(sh), w = m.scaledWidth(), h = m.scaledHeight();
        float hv = hover.get(m).animate(isHover || m == dragging);
        boolean sel = m == selected;
        float pad = 2;
        int c = sel ? ThemeManager.accent() : ColorUtil.withAlpha(0xFFFFFFFF, 0.18f + 0.3f * hv);
        if (sel && ThemeManager.glow()) CustomRenderer.glow(x - pad, y - pad, w + pad * 2, h + pad * 2, 4, 6, ColorUtil.withAlpha(ThemeManager.accent(), 0.3f));
        CustomRenderer.border(x - pad, y - pad, w + pad * 2, h + pad * 2, 4, sel ? 1.2f : 0.8f, c);
        if (sel || hv > 0.01f) {
            float a = sel ? 1f : hv;
            float prev = CustomRenderer.alpha();
            CustomRenderer.setAlpha(prev * a);
            String tag = m.name();
            float tw = CustomRenderer.width(tag, 6.8f, true) + 10;
            float ty = y - pad - 14 < 0 ? y + h + pad + 3 : y - pad - 14;
            CustomRenderer.round(x - pad, ty, tw, 11, 3, sel ? ThemeManager.accent() : ColorUtil.withAlpha(0xFF000000, 0.7f));
            CustomRenderer.text(tag, x - pad + 5, CustomRenderer.centerY(ty, 11, 6.8f), sel ? ThemeManager.onAccent() : 0xFFFFFFFF, 6.8f, true);
            float hx = x + w + pad, hy = y + h + pad;
            CustomRenderer.circle(hx, hy, 4.2f, sel ? ThemeManager.accent() : 0xCCFFFFFF);
            CustomRenderer.circle(hx, hy, 2f, 0xFFFFFFFF);
            CustomRenderer.setAlpha(prev);
        }
    }

    private void drawGuides(float sw, float sh) {
        float ax = guideXA.animate(guideX >= 0);
        float ay = guideYA.animate(guideY >= 0);
        if (guideX >= 0) lastGuideX = guideX;
        if (guideY >= 0) lastGuideY = guideY;
        int c = ThemeManager.accent();
        if (ax > 0.01f) CustomRenderer.rect(lastGuideX - 0.5f, 0, 1f, sh, ColorUtil.withAlpha(c, 0.85f * ax));
        if (ay > 0.01f) CustomRenderer.rect(0, lastGuideY - 0.5f, sw, 1f, ColorUtil.withAlpha(c, 0.85f * ay));
    }

    // ---- dragging -----------------------------------------------------------------------------------------------

    private HudModule elementAt(float mx, float my, float sw, float sh) {
        List<HudModule> list = ModuleManager.hud();
        for (int i = list.size() - 1; i >= 0; i--) {
            HudModule m = list.get(i);
            if (!m.enabled()) continue;
            if (CustomRenderer.inside(mx, my, m.screenX(sw) - 3, m.screenY(sh) - 3, m.scaledWidth() + 6, m.scaledHeight() + 6)) return m;
        }
        return null;
    }

    private boolean onHandle(HudModule m, float mx, float my, float sw, float sh) {
        float hx = m.screenX(sw) + m.scaledWidth() + 2, hy = m.screenY(sh) + m.scaledHeight() + 2;
        return Math.abs(mx - hx) <= 6 && Math.abs(my - hy) <= 6;
    }

    private void updateDrag(float mx, float my, float sw, float sh) {
        guideX = -1;
        guideY = -1;
        if (resizing != null) {
            if (!UI.leftDown) {
                resizing = null;
                return;
            }
            float baseW = Math.max(1, resizing.width());
            double s = (mx - resizeX) / baseW;
            resizing.scale.set(s);
            resizing.setScreenPos(resizeX, resizeY, sw, sh);
            return;
        }
        if (dragging == null) return;
        if (!UI.leftDown) {
            dragging = null;
            return;
        }
        float w = dragging.scaledWidth(), h = dragging.scaledHeight();
        float nx = mx - grabX, ny = my - grabY;
        if (!hasShiftDown()) {
            float th = 4f;
            float best = th;
            // horizontal snapping: left, centre, right edges to screen and other elements
            float[] targets = snapTargetsX(sw, sh);
            for (float t : targets) {
                if (t < 0) continue;
                if (Math.abs(nx - t) < best) { best = Math.abs(nx - t); nx = t; guideX = t; }
                if (Math.abs(nx + w / 2 - t) < best) { best = Math.abs(nx + w / 2 - t); nx = t - w / 2; guideX = t; }
                if (Math.abs(nx + w - t) < best) { best = Math.abs(nx + w - t); nx = t - w; guideX = t; }
            }
            best = th;
            float[] ty = snapTargetsY(sw, sh);
            for (float t : ty) {
                if (t < 0) continue;
                if (Math.abs(ny - t) < best) { best = Math.abs(ny - t); ny = t; guideY = t; }
                if (Math.abs(ny + h / 2 - t) < best) { best = Math.abs(ny + h / 2 - t); ny = t - h / 2; guideY = t; }
                if (Math.abs(ny + h - t) < best) { best = Math.abs(ny + h - t); ny = t - h; guideY = t; }
            }
        }
        nx = Math.max(0, Math.min(sw - w, nx));
        ny = Math.max(0, Math.min(sh - h, ny));
        dragging.setScreenPos(nx, ny, sw, sh);
    }

    private final float[] snapX = new float[64], snapY = new float[64];

    private float[] snapTargetsX(float sw, float sh) {
        int n = 0;
        snapX[n++] = 2;
        snapX[n++] = sw / 2;
        snapX[n++] = sw - 2;
        for (HudModule m : ModuleManager.hud()) {
            if (m == dragging || !m.enabled() || n > snapX.length - 3) continue;
            float x = m.screenX(sw);
            snapX[n++] = x;
            snapX[n++] = x + m.scaledWidth();
        }
        for (int i = n; i < snapX.length; i++) snapX[i] = -1;
        return snapX;
    }

    private float[] snapTargetsY(float sw, float sh) {
        int n = 0;
        snapY[n++] = 2;
        snapY[n++] = sh / 2;
        snapY[n++] = sh - 2;
        for (HudModule m : ModuleManager.hud()) {
            if (m == dragging || !m.enabled() || n > snapY.length - 3) continue;
            float y = m.screenY(sh);
            snapY[n++] = y;
            snapY[n++] = y + m.scaledHeight();
        }
        for (int i = n; i < snapY.length; i++) snapY[i] = -1;
        return snapY;
    }

    // ---- panels -------------------------------------------------------------------------------------------------

    private void panel(float x, float y, float w, float h) {
        float r = ThemeManager.radius();
        if (ThemeManager.shadows()) CustomRenderer.shadow(x, y + 4, w, h, r, 22, ThemeManager.shadowColor());
        CustomRenderer.roundV(x, y, w, h, r, ColorUtil.mulAlpha(ThemeManager.panel(), 0.97f), ColorUtil.mulAlpha(ThemeManager.c(ThemeManager.BG), 0.97f));
        CustomRenderer.border(x, y, w, h, r, 1f, ThemeManager.border());
    }

    private void drawToolbar(float sw, float mx, float my, float slide) {
        float pad = 6, gap = 4, h = TOOL_H;
        float titleW = CustomRenderer.width("HUD Editor", 9f, true) + 30;
        float total = pad + titleW;
        for (int i = 0; i < tools.length; i++) {
            toolW[i] = CustomRenderer.width(tools[i], 8f, true) + 30;
            total += gap + toolW[i];
        }
        total += pad;
        toolbarW = total;
        toolbarX = (sw - total) / 2;
        toolbarY = 10 - slide;
        panel(toolbarX, toolbarY, total, h);
        float x = toolbarX + pad;
        IconManager.draw("layout", x + 6, toolbarY + 9, 12, ThemeManager.accent());
        CustomRenderer.text("HUD Editor", x + 23, CustomRenderer.centerY(toolbarY, h, 9f), ThemeManager.text(), 9f, true);
        x += titleW;
        for (int i = 0; i < tools.length; i++) {
            x += gap;
            toolX[i] = x;
            float hv = toolHover[i].animate(CustomRenderer.inside(mx, my, x, toolbarY + 4, toolW[i], h - 8) || (i == 1 && layoutsOpen) || (i == 0 && panelsHidden));
            Widgets.button(x, toolbarY + 4, toolW[i], h - 8, tools[i], toolIcons[i], i == 4 ? Widgets.Style.PRIMARY : Widgets.Style.GHOST, hv, 0);
            x += toolW[i];
        }
    }

    private void drawElementList(float sh, float mx, float my, float slide) {
        List<HudModule> mods = ModuleManager.hud();
        listX = 10 - slide;
        listY = 50;
        listContentH = mods.size() * ROW_H;
        listH = Math.min(listContentH + 38, sh - listY - 10);
        panel(listX, listY, LIST_W, listH);
        CustomRenderer.text("Elements", listX + 12, listY + 11, ThemeManager.text(), 9f, true);
        int on = 0;
        for (HudModule m : mods) if (m.enabled()) on++;
        CustomRenderer.textRight(on + "/" + mods.size(), listX + LIST_W - 12, listY + 12, ThemeManager.textDim(), 7.5f, false);
        float bodyY = listY + 30, bodyH = listH - 34;
        float maxScroll = Math.max(0, listContentH - bodyH);
        listScroll = Math.max(0, Math.min(maxScroll, listScroll));
        CustomRenderer.pushClip(listX, bodyY, LIST_W, bodyH);
        float y = bodyY - listScroll;
        for (HudModule m : mods) {
            boolean over = CustomRenderer.inside(mx, my, listX + 6, y, LIST_W - 12, ROW_H) && CustomRenderer.inside(mx, my, listX, bodyY, LIST_W, bodyH) && !UI.modal();
            float hv = rowHover.get(m).animate(over);
            float t = rowOn.get(m).animate(m.enabled());
            boolean sel = m == selected;
            float r = Math.min(ThemeManager.radius(), 7);
            if (sel) CustomRenderer.round(listX + 6, y + 1, LIST_W - 12, ROW_H - 2, r, ColorUtil.withAlpha(ThemeManager.accent(), 0.14f));
            else if (hv > 0.01f) CustomRenderer.round(listX + 6, y + 1, LIST_W - 12, ROW_H - 2, r, ThemeManager.overlay(0.05f * hv));
            IconManager.draw(m.icon(), listX + 13, y + 6, 12, sel ? ThemeManager.accent() : ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), Math.max(hv, t * 0.6f)));
            CustomRenderer.text(m.name(), listX + 32, CustomRenderer.centerY(y, ROW_H, 8f), ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.text(), 0.4f + 0.6f * t), 8f, sel);
            Widgets.toggle(listX + LIST_W - 12 - Widgets.SWITCH_W, y + (ROW_H - Widgets.SWITCH_H) / 2, t, hv * 0.5f);
            y += ROW_H;
        }
        CustomRenderer.popClip();
    }

    private void rebuildInspector() {
        inspector.clear();
        inspectorFor = selected;
        inspScrollTarget = 0;
        inspectorScroll.set(0);
        if (selected == null) return;
        HudModule m = selected;
        inspector.add(new ToggleRow("Visible", "Show this element on the HUD", m::enabled, v -> m.setEnabled(v, false), () -> true).bold());
        inspector.add(new SectionComponent("Appearance"));
        for (Setting<?> s : m.settings()) inspector.add(Components.create(s));
        inspector.add(new SectionComponent("Position"));
        inspector.add(new ButtonComponent("Reset position", "reset", Widgets.Style.SECONDARY, () -> {
            m.resetPosition();
            m.scale.reset();
        }));
    }

    private void drawInspector(float sw, float sh, float mx, float my, float slide) {
        if (selected != inspectorFor && selected != null) rebuildInspector();
        float a = inspectorAnim.animate(selected != null);
        if (a <= 0.01f || inspectorFor == null) return;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * a);
        inspX = sw - INSPECTOR_W - 10 + (1 - a) * 30 + slide;
        inspY = 50;
        inspH = Math.min(inspContentH + 52, sh - inspY - 10);
        panel(inspX, inspY, INSPECTOR_W, inspH);
        HudModule m = inspectorFor;
        CustomRenderer.round(inspX + 12, inspY + 10, 22, 22, 7, ColorUtil.withAlpha(ThemeManager.accent(), 0.15f));
        IconManager.draw(m.icon(), inspX + 17, inspY + 15, 12, ThemeManager.accent());
        CustomRenderer.text(m.name(), inspX + 42, inspY + 11, ThemeManager.text(), 9.5f, true);
        CustomRenderer.text(m.category().displayName + " · " + m.scale.display(), inspX + 42, inspY + 23, ThemeManager.textDim(), 7f, false);
        float bodyY = inspY + 42, bodyH = inspH - 46;
        float maxScroll = Math.max(0, inspContentH - bodyH);
        inspScrollTarget = Math.max(0, Math.min(maxScroll, inspScrollTarget));
        float s = inspectorScroll.animate(inspScrollTarget);
        boolean in = CustomRenderer.inside(mx, my, inspX, bodyY, INSPECTOR_W, bodyH) && !UI.modal();
        CustomRenderer.pushClip(inspX, bodyY, INSPECTOR_W, bodyH);
        inspContentH = inspector.render(inspX + 12, bodyY + 2 - s, INSPECTOR_W - 24, in ? mx : -10000, in ? my : -10000) + 8;
        CustomRenderer.popClip();
        if (maxScroll > 1) {
            float thumbH = Math.max(18, bodyH * bodyH / inspContentH);
            float thumbY = bodyY + (bodyH - thumbH) * (s / maxScroll);
            CustomRenderer.round(inspX + INSPECTOR_W - 5, thumbY, 2.5f, thumbH, 1.25f, ThemeManager.overlay(0.18f));
        }
        CustomRenderer.setAlpha(prev);
    }

    private void drawLayouts(float mx, float my) {
        float a = layoutsAnim.animate(layoutsOpen);
        if (a <= 0.01f) return;
        popX = toolX[1];
        popY = toolbarY + TOOL_H + 6;
        float rowH = 22;
        int n = Math.max(1, layouts.size());
        popH = 10 + n * rowH + 8 + 24 + 8;
        float prev = CustomRenderer.alpha();
        CustomRenderer.setAlpha(prev * a);
        CustomRenderer.pushScale(popX + 20, popY, 0.94f + 0.06f * a);
        panel(popX, popY, popW, popH);
        float y = popY + 8;
        if (layouts.isEmpty()) {
            CustomRenderer.text("No saved layouts yet", popX + 12, CustomRenderer.centerY(y, rowH, 8f), ThemeManager.textDim(), 8f, false);
        }
        while (layoutHover.size() < layouts.size()) layoutHover.add(new Animation(0f, 18f));
        for (int i = 0; i < layouts.size(); i++) {
            boolean over = CustomRenderer.inside(mx, my, popX + 6, y, popW - 12, rowH) && !UI.modal();
            float hv = layoutHover.get(i).animate(over);
            if (hv > 0.01f) CustomRenderer.round(popX + 6, y, popW - 12, rowH, 6, ThemeManager.overlay(0.05f * hv));
            IconManager.draw("layout", popX + 13, y + 6, 10, ColorUtil.lerp(ThemeManager.textDim(), ThemeManager.accent(), hv));
            CustomRenderer.text(layouts.get(i), popX + 30, CustomRenderer.centerY(y, rowH, 8f), ThemeManager.text(), 8f, false);
            boolean trashOver = CustomRenderer.inside(mx, my, popX + popW - 28, y + 3, 16, 16);
            IconManager.draw("trash", popX + popW - 25, y + 6, 10, trashOver ? ThemeManager.danger() : ColorUtil.withAlpha(ThemeManager.textDim(), 0.3f + 0.7f * hv));
            y += rowH;
        }
        if (layouts.isEmpty()) y += rowH;
        y += 4;
        CustomRenderer.rect(popX + 10, y, popW - 20, 0.7f, ThemeManager.overlay(0.07f));
        y += 6;
        boolean saveOver = CustomRenderer.inside(mx, my, popX + 8, y, popW - 16, 24);
        Widgets.button(popX + 8, y, popW - 16, 24, "Save current as…", "plus", Widgets.Style.SECONDARY, saveOver ? 1f : 0f, 0);
        CustomRenderer.pop();
        CustomRenderer.setAlpha(prev);
    }

    private void drawHint(float sw, float sh) {
        String hint = "Drag to move  ·  corner to resize  ·  Shift disables snapping  ·  arrows nudge  ·  Tab hides panels";
        float w = CustomRenderer.width(hint, 7f, false) + 20;
        float x = (sw - w) / 2, y = sh - 24;
        CustomRenderer.round(x, y, w, 15, 7.5f, 0x99000000);
        CustomRenderer.text(hint, x + 10, CustomRenderer.centerY(y, 15, 7f), 0xCCFFFFFF, 7f, false);
    }

    private boolean overPanels(float mx, float my) {
        if (CustomRenderer.inside(mx, my, toolbarX, toolbarY, toolbarW, TOOL_H)) return true;
        if (!panelsHidden && CustomRenderer.inside(mx, my, listX, listY, LIST_W, listH)) return true;
        if (!panelsHidden && selected != null && CustomRenderer.inside(mx, my, inspX, inspY, INSPECTOR_W, inspH)) return true;
        return layoutsOpen && CustomRenderer.inside(mx, my, popX, popY, popW, popH);
    }

    // ---- actions ------------------------------------------------------------------------------------------------

    private void toolAction(int i) {
        switch (i) {
            case 0 -> panelsHidden = !panelsHidden;
            case 1 -> {
                layoutsOpen = !layoutsOpen;
                if (layoutsOpen) layouts = ConfigurationManager.listLayouts();
            }
            case 2 -> ConfirmDialog.confirm("Reset HUD layout?", "Every element returns to its default position and size.", "Reset", true, () -> {
                HudManager.resetPositions();
                NotificationManager.push("HUD Editor", "Layout reset", NotificationManager.Type.INFO);
            });
            case 3 -> {
                ConfigurationManager.save();
                NotificationManager.push("HUD Editor", "Layout saved", NotificationManager.Type.SUCCESS);
            }
            default -> close();
        }
    }

    private void saveAs() {
        layoutsOpen = false;
        UI.openDialog(new ConfirmDialog("Save layout", "Store the current positions, sizes and styles under a name.", "Save", false, null)
                .withInput("Layout name", "Layout " + (layouts.size() + 1), name -> {
                    String clean = ConfigurationManager.sanitizeName(name);
                    if (ConfigurationManager.saveLayout(clean)) NotificationManager.push("Layout saved", clean, NotificationManager.Type.SUCCESS);
                    layouts = ConfigurationManager.listLayouts();
                }));
    }

    // ---- input --------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closing) return true;
        float mx = (float) mouseX, my = (float) mouseY;
        float sw = width, sh = height;
        if (button == 0) UI.leftDown = true;
        UI.keyCapture = null;
        if (UI.dialog != null) {
            UI.dialog.mouseClicked(mx, my, button);
            return true;
        }
        if (layoutsOpen) {
            if (CustomRenderer.inside(mx, my, popX, popY, popW, popH)) {
                float y = popY + 8;
                for (int i = 0; i < layouts.size(); i++) {
                    String name = layouts.get(i);
                    if (CustomRenderer.inside(mx, my, popX + popW - 28, y + 3, 16, 16)) {
                        ConfirmDialog.confirm("Delete “" + name + "”?", "This layout file will be removed permanently.", "Delete", true, () -> {
                            ConfigurationManager.deleteLayout(name);
                            layouts = ConfigurationManager.listLayouts();
                        });
                        return true;
                    }
                    if (CustomRenderer.inside(mx, my, popX + 6, y, popW - 12, 22)) {
                        if (ConfigurationManager.loadLayout(name)) NotificationManager.push("Layout loaded", name, NotificationManager.Type.SUCCESS);
                        layoutsOpen = false;
                        inspectorFor = null;
                        return true;
                    }
                    y += 22;
                }
                saveAs();
                return true;
            }
            if (!CustomRenderer.inside(mx, my, toolX[1], toolbarY, toolW[1], TOOL_H)) layoutsOpen = false;
        }
        if (CustomRenderer.inside(mx, my, toolbarX, toolbarY, toolbarW, TOOL_H)) {
            for (int i = 0; i < tools.length; i++) {
                if (CustomRenderer.inside(mx, my, toolX[i], toolbarY + 4, toolW[i], TOOL_H - 8)) {
                    toolAction(i);
                    return true;
                }
            }
            return true;
        }
        if (!panelsHidden && CustomRenderer.inside(mx, my, listX, listY, LIST_W, listH)) {
            float bodyY = listY + 30;
            float y = bodyY - listScroll;
            for (HudModule m : ModuleManager.hud()) {
                if (CustomRenderer.inside(mx, my, listX + 6, y, LIST_W - 12, ROW_H) && my >= bodyY) {
                    if (mx > listX + LIST_W - 12 - Widgets.SWITCH_W - 4) m.setEnabled(!m.enabled(), false);
                    else selected = m;
                    return true;
                }
                y += ROW_H;
            }
            return true;
        }
        if (!panelsHidden && selected != null && CustomRenderer.inside(mx, my, inspX, inspY, INSPECTOR_W, inspH)) {
            inspector.mouseClicked(mx, my, button);
            return true;
        }
        if (UI.focused != null) UI.focused.unfocus();
        // resize handle of the selected element first
        if (selected != null && selected.enabled() && onHandle(selected, mx, my, sw, sh) && button == 0) {
            resizing = selected;
            resizeX = selected.screenX(sw);
            resizeY = selected.screenY(sh);
            return true;
        }
        HudModule hit = elementAt(mx, my, sw, sh);
        if (hit != null) {
            selected = hit;
            if (button == 0) {
                if (onHandle(hit, mx, my, sw, sh)) {
                    resizing = hit;
                    resizeX = hit.screenX(sw);
                    resizeY = hit.screenY(sh);
                } else {
                    dragging = hit;
                    grabX = mx - hit.screenX(sw);
                    grabY = my - hit.screenY(sh);
                }
            }
            return true;
        }
        selected = null;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            UI.leftDown = false;
            dragging = null;
            resizing = null;
        }
        inspector.mouseReleased((float) mouseX, (float) mouseY, button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        float mx = (float) mouseX, my = (float) mouseY;
        if (selected != null && CustomRenderer.inside(mx, my, inspX, inspY, INSPECTOR_W, inspH)) {
            inspScrollTarget -= (float) verticalAmount * 28f;
        } else if (CustomRenderer.inside(mx, my, listX, listY, LIST_W, listH)) {
            listScroll -= (float) verticalAmount * 24f;
        } else {
            HudModule hit = elementAt(mx, my, width, height);
            if (hit != null) hit.scale.set(hit.scale.get() + verticalAmount * 0.05);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (UI.keyCapture != null) {
            if (UI.keyCapture.capture(keyCode)) UI.keyCapture = null;
            return true;
        }
        if (UI.dialog != null) return UI.dialog.keyPressed(keyCode, scanCode, modifiers);
        if (UI.focused != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) UI.focused.unfocus();
            else UI.focused.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (layoutsOpen) layoutsOpen = false;
            else if (selected != null) selected = null;
            else close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            panelsHidden = !panelsHidden;
            return true;
        }
        if (inspector.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (selected != null) {
            float step = hasShiftDown() ? 5 : 1;
            float x = selected.screenX(width), y = selected.screenY(height);
            switch (keyCode) {
                case GLFW.GLFW_KEY_LEFT -> selected.setScreenPos(Math.max(0, x - step), y, width, height);
                case GLFW.GLFW_KEY_RIGHT -> selected.setScreenPos(Math.min(width - selected.scaledWidth(), x + step), y, width, height);
                case GLFW.GLFW_KEY_UP -> selected.setScreenPos(x, Math.max(0, y - step), width, height);
                case GLFW.GLFW_KEY_DOWN -> selected.setScreenPos(x, Math.min(height - selected.scaledHeight(), y + step), width, height);
                case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
                    selected.setEnabled(false, false);
                    selected = null;
                }
                default -> {
                }
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (UI.dialog != null) return UI.dialog.charTyped(chr, modifiers);
        if (UI.focused != null) return UI.focused.charTyped(chr, modifiers);
        return inspector.charTyped(chr, modifiers);
    }

    @Override
    public void close() {
        if (closing) return;
        closing = true;
        ConfigurationManager.save();
        UI.reset();
        if (client != null) {
            if (parent instanceof dev.lumen.gui.ClickGuiScreen) dev.lumen.LumenClient.openClickGui();
            else client.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        ConfigurationManager.save();
    }
}
