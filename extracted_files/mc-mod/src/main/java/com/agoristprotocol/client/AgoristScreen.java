package com.agoristprotocol.client;

import com.agoristprotocol.game.GameRuntime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public final class AgoristScreen extends Screen {
    public enum Page {
        JOURNAL, INVENTORY, MARKET, FACTIONS, BUSINESS, CONTRACTS, MAP
    }

    private static final Page[] PAGES = Page.values();
    private Page currentPage;

    public AgoristScreen(Page initial) {
        super(Text.literal("The Agorist Protocol — Field Terminal"));
        this.currentPage = initial != null ? initial : Page.JOURNAL;
    }

    @Override
    protected void init() {
        clearChildren();
        int left = 24;
        int top = 34;
        int tabW = Math.max(64, (width - 48 - (PAGES.length - 1) * 4) / PAGES.length);
        for (int i = 0; i < PAGES.length; i++) {
            final Page p = PAGES[i];
            int bx = left + i * (tabW + 4);
            ButtonWidget btn = ButtonWidget.builder(Text.literal(p.name()), b -> {
                currentPage = p;
                init();
            }).dimensions(bx, top, tabW, 20).build();
            if (p == currentPage) btn.active = false;
            addDrawableChild(btn);
        }

        int y = 64;
        GameRuntime rt = GameRuntime.get();
        switch (currentPage) {
            case JOURNAL -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("Rest / Advance Day"), b -> {
                    rt.rest();
                    init();
                }).dimensions(left, y, 160, 20).build());
            }
            case INVENTORY -> {
                int idx = 0;
                for (GameRuntime.RecipeDef rec : rt.recipes()) {
                    int rx = left + (idx % 2) * 210;
                    int ry = height - 66 + (idx / 2) * 24;
                    if (ry + 20 < height - 8) {
                        addDrawableChild(ButtonWidget.builder(Text.literal("Craft: " + rec.name()), b -> {
                            rt.craft(rec.id());
                            init();
                        }).dimensions(rx, ry, 202, 20).build());
                    }
                    idx++;
                }
            }
            case MARKET -> {
                int row = 0;
                for (String itemId : rt.items().keySet()) {
                    int py = 86 + row * 24;
                    if (py + 20 > height - 34) break;
                    addDrawableChild(ButtonWidget.builder(Text.literal("Buy 1"), b -> {
                        rt.buy(itemId, 1);
                        init();
                    }).dimensions(width - 150, py, 56, 20).build());
                    addDrawableChild(ButtonWidget.builder(Text.literal("Sell 1"), b -> {
                        rt.sell(itemId, 1);
                        init();
                    }).dimensions(width - 88, py, 56, 20).build());
                    row++;
                }
            }
            case FACTIONS -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("Break NAP (Harm Civilian)"), b -> {
                    rt.nonAggressionViolation();
                    init();
                }).dimensions(left, height - 36, 210, 20).build());
            }
            case BUSINESS -> {
                int row = 0;
                for (GameRuntime.BusinessView bv : rt.businesses()) {
                    int by = 86 + row * 28;
                    if (by + 20 > height - 34) break;
                    if (bv.level() == 0) {
                        addDrawableChild(ButtonWidget.builder(Text.literal("Buy (" + bv.nextCost() + " XMR)"), b -> {
                            rt.buyBusiness(bv.id());
                            init();
                        }).dimensions(width - 140, by, 110, 20).build());
                    } else {
                        addDrawableChild(ButtonWidget.builder(Text.literal("Up Lv." + (bv.level() + 1) + " (" + bv.nextCost() + ")"), b -> {
                            rt.upgradeBusiness(bv.id());
                            init();
                        }).dimensions(width - 140, by, 110, 20).build());
                    }
                    row++;
                }
            }
            case CONTRACTS -> {
                int row = 0;
                for (GameRuntime.ContractDef c : rt.contractsForCurrentZone()) {
                    int cy = 86 + row * 34;
                    if (cy + 20 > height - 34) break;
                    addDrawableChild(ButtonWidget.builder(Text.literal("Accept"), b -> {
                        rt.acceptContract(c.id());
                        init();
                    }).dimensions(width - 105, cy, 75, 20).build());
                    row++;
                }
            }
            case MAP -> {
                int row = 0;
                for (String dest : GameRuntime.ZONES) {
                    if (dest.equals(rt.district())) continue;
                    boolean reachable = rt.availableRoutes().contains(dest);
                    int dy = 86 + row * 28;
                    ButtonWidget tb = ButtonWidget.builder(Text.literal("Travel (" + rt.travelCost(dest) + " XMR)"), b -> {
                        rt.travel(dest);
                        init();
                    }).dimensions(width - 155, dy, 125, 20).build();
                    tb.active = reachable;
                    addDrawableChild(tb);
                    row++;
                }
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> {
            try {
                rt.save(AgoristClient.saveFilePath(client));
                rt.notifyStatus("Saved game state.");
            } catch (IOException ex) {
                rt.notifyStatus("Save error: " + ex.getMessage());
            }
            init();
        }).dimensions(width - 186, height - 28, 54, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Load"), b -> {
            try {
                rt.load(AgoristClient.saveFilePath(client));
            } catch (IOException ex) {
                rt.notifyStatus("Load error: " + ex.getMessage());
            }
            init();
        }).dimensions(width - 126, height - 28, 54, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close())
            .dimensions(width - 66, height - 28, 42, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xE6070B12);
        ctx.drawBorder(16, 12, width - 32, height - 24, 0xFF35D18B);
        GameRuntime rt = GameRuntime.get();
        ctx.drawText(textRenderer, "THE AGORIST PROTOCOL // " + rt.statusLine(), 24, 18, 0xFF35D18B, true);

        int x = 24;
        int y = 62;
        switch (currentPage) {
            case JOURNAL -> {
                y += 26;
                ctx.drawText(textRenderer, "CAMPAIGN: Act " + rt.act() + " — " + rt.actName() + " (Collapse: " + rt.collapseIndex() + "%)", x, y, 0xFFF2C14E, true);
                y += 16;
                for (GameRuntime.QuestView qv : rt.questJournal()) {
                    if (y > height - 40) break;
                    ctx.drawText(textRenderer, "[" + qv.status() + "] " + qv.title() + " (Act " + qv.act() + ")", x, y, 0xFFE6ECF2, false);
                    y += 14;
                }
            }
            case INVENTORY -> {
                ctx.drawText(textRenderer, String.format("Carried: %d/%d | XMR-X: %.1f | Gold: %.1fg | Contraband: %.1f",
                    rt.carriedCount(), GameRuntime.MAX_INVENTORY_CAPACITY, rt.credits(), rt.goldGrams(), rt.contrabandValue()), x, y, 0xFFF2C14E, false);
                y += 16;
                for (Map.Entry<String, Integer> e : rt.inventory().entrySet()) {
                    if (y > height - 80) break;
                    ctx.drawText(textRenderer, "- " + rt.itemName(e.getKey()) + " x" + e.getValue(), x, y, 0xFFD0D8E0, false);
                    y += 14;
                }
            }
            case MARKET -> {
                ctx.drawText(textRenderer, "OFF-LEDGER EXCHANGE (XMR-X: " + rt.credits() + ")", x, y, 0xFFF2C14E, true);
                y += 24;
                for (String itemId : rt.items().keySet()) {
                    if (y > height - 34) break;
                    ctx.drawText(textRenderer, String.format("%s | Stock: %d | Price: %.1f | Have: %d",
                        rt.itemName(itemId), rt.marketStock(itemId), rt.price(itemId), rt.itemCount(itemId)), x, y + 4, 0xFFD0D8E0, false);
                    y += 24;
                }
            }
            case FACTIONS -> {
                ctx.drawText(textRenderer, "FACTION & SYNDICATE STANDING (NAP Rep: " + rt.generalReputation() + "/100)", x, y, 0xFFF2C14E, true);
                y += 18;
                for (Map.Entry<String, Double> e : rt.reputation().entrySet()) {
                    ctx.drawText(textRenderer, String.format("- %s: %.0f / 100", e.getKey(), e.getValue()), x, y, 0xFFD0D8E0, false);
                    y += 16;
                }
                ctx.drawText(textRenderer, "Notice: " + rt.lastNotification(), x, height - 56, 0xFFFFD166, false);
            }
            case BUSINESS -> {
                ctx.drawText(textRenderer, "COOPERATIVE VENTURES (Daily Passive Income: +" + rt.totalDailyBusinessIncome() + " XMR-X)", x, y, 0xFFF2C14E, true);
                y += 24;
                for (GameRuntime.BusinessView bv : rt.businesses()) {
                    if (y > height - 34) break;
                    ctx.drawText(textRenderer, String.format("%s [%s] | Lv.%d | Income: +%.1f/day",
                        bv.name(), bv.district(), bv.level(), bv.dailyIncome()), x, y + 4, 0xFFD0D8E0, false);
                    y += 28;
                }
            }
            case CONTRACTS -> {
                ctx.drawText(textRenderer, "CONTRACTS IN " + rt.district().toUpperCase(), x, y, 0xFFF2C14E, true);
                y += 24;
                List<GameRuntime.ContractDef> list = rt.contractsForCurrentZone();
                if (list.isEmpty()) {
                    ctx.drawText(textRenderer, "No contracts here. Travel to another network in MAP.", x, y, 0xFFB0BEC5, false);
                }
                for (GameRuntime.ContractDef c : list) {
                    if (y > height - 34) break;
                    ctx.drawText(textRenderer, String.format("%s (Cost %.1f, Reward %.1f, Heat +%.0f%%, Collapse +%.1f%%)",
                        c.title(), c.cost(), c.reward(), c.heatDelta(), c.collapseDelta()), x, y + 4, 0xFFD0D8E0, false);
                    y += 34;
                }
            }
            case MAP -> {
                ctx.drawText(textRenderer, "NETWORK ATLAS — Current: " + rt.locationName(), x, y, 0xFFF2C14E, true);
                y += 24;
                for (String z : GameRuntime.ZONES) {
                    if (z.equals(rt.district())) continue;
                    if (y > height - 34) break;
                    boolean reachable = rt.availableRoutes().contains(z);
                    ctx.drawText(textRenderer, rt.zoneLabel(z) + (reachable ? " [DIRECT]" : " [VIA ADJACENT]"), x, y + 4,
                        reachable ? 0xFF9EE493 : 0xFF78909C, false);
                    y += 28;
                }
            }
        }

        ctx.drawText(textRenderer, rt.lastNotification(), 24, height - 24, 0xFFFFD166, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
