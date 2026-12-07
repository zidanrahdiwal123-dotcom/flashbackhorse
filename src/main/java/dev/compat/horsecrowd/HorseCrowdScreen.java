package dev.compat.horsecrowd;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The menu: page 0 = crowd settings and route, page 1 = equipment (whole crowd or one rider). */
final class HorseCrowdScreen extends Screen {

    /** Equipment rows in display order, as EquipmentSlot ordinals. */
    private static final int[] SLOT_ORDER = {5, 4, 3, 2, 0, 1};
    private static final String[] SLOT_LABEL = {
            "Main hand", "Off hand", "Feet", "Legs", "Chest", "Head"
    };

    private static int page;
    private static boolean individual;
    private static int member;

    private record Label(int x, int y, String text) {}

    private final CrowdSettings s = CrowdSettings.INSTANCE;
    private final List<Label> labels = new ArrayList<>();
    private final EditBox[] gearBoxes = new EditBox[CrowdSettings.SLOTS];
    private List<String> horseChoices;
    private List<String> poolChoices;
    private boolean loading;
    private String status = "";

    HorseCrowdScreen() {
        super(Component.literal("Horse Crowd"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- layout ---------------------------------------------------------------------

    @Override
    protected void init() {
        labels.clear();
        if (horseChoices == null) {
            horseChoices = HorseTypes.choices();
        }
        if (poolChoices == null) {
            poolChoices = new ArrayList<>();
            poolChoices.add("");
            poolChoices.addAll(ActorsApi.poolNames());
        }
        if (!horseChoices.contains(s.horseType)) {
            s.horseType = HorseTypes.VANILLA;
        }
        if (!poolChoices.contains(s.skinPool)) {
            s.skinPool = "";
        }

        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("Crowd"), b -> {
            page = 0;
            rebuildWidgets();
        }).bounds(cx - 82, 6, 80, 20).build()).active = page != 0;
        addRenderableWidget(Button.builder(Component.literal("Equipment"), b -> {
            page = 1;
            rebuildWidgets();
        }).bounds(cx + 2, 6, 80, 20).build()).active = page != 1;

        if (page == 0) {
            initCrowdPage(cx);
        } else {
            initEquipmentPage(cx);
        }
    }

    private int rowY(int row) {
        return 34 + row * 24;
    }

    private void initCrowdPage(int cx) {
        int lx = cx - 208;
        int rx = cx + 8;
        int fieldX = 88;

        labels.add(new Label(lx, rowY(0) + 6, "Riders (1-400)"));
        field(lx + fieldX, rowY(0), 112, String.valueOf(s.count), v -> {
            Integer n = parseInt(v);
            if (n != null) {
                s.count = Math.max(1, Math.min(CrowdSettings.MAX_COUNT, n));
            }
        });

        addRenderableWidget(CycleButton.<Formation>builder(f -> Component.literal(f.label))
                .withValues(Formation.values())
                .withInitialValue(s.formation)
                .create(lx, rowY(1), 200, 20, Component.literal("Formation"), (b, v) -> s.formation = v));

        labels.add(new Label(lx, rowY(2) + 6, "Side gap"));
        field(lx + fieldX, rowY(2), 112, String.valueOf(s.sideGap), v -> {
            Double d = parseDouble(v);
            if (d != null) {
                s.sideGap = Math.max(1.0, Math.min(20.0, d));
            }
        });

        labels.add(new Label(lx, rowY(3) + 6, "Rank gap"));
        field(lx + fieldX, rowY(3), 112, String.valueOf(s.rankGap), v -> {
            Double d = parseDouble(v);
            if (d != null) {
                s.rankGap = Math.max(1.0, Math.min(30.0, d));
            }
        });

        labels.add(new Label(lx, rowY(4) + 6, "Per rank"));
        field(lx + fieldX, rowY(4), 112, String.valueOf(s.perRank), v -> {
            Integer n = parseInt(v);
            if (n != null) {
                s.perRank = Math.max(1, Math.min(60, n));
            }
        });

        addRenderableWidget(CycleButton.<Gait>builder(g -> Component.literal(g.label))
                .withValues(Gait.values())
                .withInitialValue(s.gait)
                .create(lx, rowY(5), 200, 20, Component.literal("Gait"), (b, v) -> s.gait = v));

        labels.add(new Label(lx, rowY(6) + 6, "Gallop speed"));
        field(lx + fieldX, rowY(6), 112, String.valueOf(s.gallopSpeed), v -> {
            Double d = parseDouble(v);
            if (d != null) {
                s.gallopSpeed = Math.max(2.0, Math.min(30.0, d));
            }
        });

        labels.add(new Label(lx, rowY(7) + 6, "Hold at end (s)"));
        field(lx + fieldX, rowY(7), 112, String.valueOf(s.holdSeconds), v -> {
            Double d = parseDouble(v);
            if (d != null) {
                s.holdSeconds = Math.max(0.0, Math.min(120.0, d));
            }
        });

        // right column
        addRenderableWidget(CycleButton.<String>builder(v -> Component.literal(HorseTypes.label(v)))
                .withValues(horseChoices)
                .withInitialValue(s.horseType)
                .create(rx, rowY(0), 200, 20, Component.literal("Horse"), (b, v) -> s.horseType = v));

        addRenderableWidget(CycleButton.<String>builder(
                        v -> Component.literal(v.isEmpty() ? "None" : v))
                .withValues(poolChoices)
                .withInitialValue(s.skinPool)
                .create(rx, rowY(1), 200, 20, Component.literal("Skin pool"), (b, v) -> s.skinPool = v));

        addRenderableWidget(Button.builder(Component.literal("Reroll seed"), b -> {
            s.seed = new Random().nextLong();
            status = "New seed.";
        }).bounds(rx, rowY(2), 98, 20).build());
        addRenderableWidget(CycleButton.booleanBuilder(Component.literal("New"), Component.literal("Keep"))
                .withInitialValue(s.newSeedEachTime)
                .create(rx + 102, rowY(2), 98, 20, Component.literal("Seed"), (b, v) -> s.newSeedEachTime = v));

        addRenderableWidget(Button.builder(Component.literal("Pick route in the world"), b -> {
            RoutePicker.begin();
        }).bounds(rx, rowY(3), 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear route"), b -> {
            s.route.clear();
        }).bounds(rx, rowY(4), 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Remove last point"), b -> {
            if (!s.route.isEmpty()) {
                s.route.remove(s.route.size() - 1);
            }
        }).bounds(rx + 102, rowY(4), 98, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Generate riders"), b -> {
            String error = CrowdGenerator.start(s);
            status = error == null ? "Building... progress appears in chat." : error;
        }).bounds(rx, rowY(6), 200, 20).build());
    }

    private void initEquipmentPage(int cx) {
        int lx = cx - 100;

        addRenderableWidget(CycleButton.booleanBuilder(Component.literal("One rider"), Component.literal("Whole crowd"))
                .withInitialValue(individual)
                .create(lx, rowY(0), 200, 20, Component.literal("Editing"), (b, v) -> {
                    individual = v;
                    rebuildWidgets();
                }));

        if (individual) {
            member = Math.max(0, Math.min(s.count - 1, member));
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                member = Math.max(0, member - 1);
                refreshGear();
            }).bounds(lx, rowY(1), 30, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                member = Math.min(s.count - 1, member + 1);
                refreshGear();
            }).bounds(lx + 170, rowY(1), 30, 20).build());
        }

        int top = rowY(2);
        for (int k = 0; k < SLOT_ORDER.length; k++) {
            int slot = SLOT_ORDER[k];
            int y = top + k * 24;
            labels.add(new Label(lx, y + 6, SLOT_LABEL[slot]));
            EditBox box = new EditBox(this.font, lx + 70, y, 130, 20, Component.empty());
            box.setMaxLength(100);
            box.setHint(Component.literal(individual ? "inherit" : "e.g. minecraft:iron_helmet"));
            box.setResponder(v -> {
                if (loading) {
                    return;
                }
                String value = v.isBlank() ? null : v.trim();
                if (individual) {
                    s.memberGear.computeIfAbsent(member, key -> new String[CrowdSettings.SLOTS])[slot] = value;
                } else {
                    s.crowdGear[slot] = value;
                }
            });
            addRenderableWidget(box);
            gearBoxes[slot] = box;
        }
        refreshGear();

        addRenderableWidget(Button.builder(Component.literal("Clear this list"), b -> {
            if (individual) {
                s.memberGear.remove(member);
            } else {
                java.util.Arrays.fill(s.crowdGear, null);
            }
            refreshGear();
        }).bounds(lx, top + SLOT_ORDER.length * 24, 200, 20).build());
    }

    private void refreshGear() {
        loading = true;
        String[] own = individual ? s.memberGear.get(member) : s.crowdGear;
        for (int slot = 0; slot < CrowdSettings.SLOTS; slot++) {
            EditBox box = gearBoxes[slot];
            if (box != null) {
                String value = own == null ? null : own[slot];
                box.setValue(value == null ? "" : value);
            }
        }
        loading = false;
    }

    private EditBox field(int x, int y, int w, String value, Consumer<String> onChange) {
        EditBox box = new EditBox(this.font, x, y, w, 20, Component.empty());
        box.setMaxLength(24);
        box.setValue(value);
        box.setResponder(onChange);
        addRenderableWidget(box);
        return box;
    }

    private static Integer parseInt(String v) {
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseDouble(String v) {
        try {
            return Double.parseDouble(v.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---- drawing --------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        for (Label l : labels) {
            g.drawString(this.font, l.text(), l.x(), l.y(), 0xE0E0E0);
        }
        int cx = this.width / 2;
        if (page == 0) {
            PathModel path = new PathModel(s.route);
            double speed = Math.max(0.5, s.gait.speed(s.gallopSpeed));
            String info = "Route: " + s.route.size() + " points, " + Math.round(path.length) + " m, "
                    + Math.round(path.length / speed) + " s at " + speed + " blocks/s";
            g.drawString(this.font, info, cx + 8, rowY(5) + 6, path.valid() ? 0xA0FFA0 : 0xFFA0A0);
        } else if (individual) {
            g.drawCenteredString(this.font, "Rider " + (member + 1) + " of " + s.count,
                    cx, rowY(1) + 6, 0xFFFFFF);
        }
        if (!status.isEmpty()) {
            g.drawCenteredString(this.font, status, cx, this.height - 16, 0xFFFF80);
        }
    }
}
