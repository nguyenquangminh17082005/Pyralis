package io.github.pyralis.economy;

import io.github.pyralis.progression.*;
import java.util.Objects;

/** Bound to an actual cleared source room. UI sends an ID and quote revision, never a price. */
public final class ShopService {
    public record Result(boolean success, String message) {}
    private final CampaignSession campaign;
    private final RoomSession room;
    private final TransitionContext context;
    private final EconomyCatalog catalog = EconomyData.catalog();
    private boolean open;
    private long revision;
    public ShopService(CampaignSession campaign, RoomSession room, TransitionContext context) {
        this.campaign = Objects.requireNonNull(campaign); this.room = Objects.requireNonNull(room);
        this.context = Objects.requireNonNull(context);
    }
    public boolean open() { open = validSource(); return open; }
    public boolean isOpen() { return open && validSource(); }
    public void close() { open = false; revision++; }
    public long revision() { return revision; }
    public TransitionContext context() { return context; }
    private boolean validSource() {
        return room.matchesCampaign(campaign) && room.getState() == RoomState.PORTAL_READY && campaign.isShopUnlocked() && context.viaShop()
                && campaign.getCampaignId().equals(context.campaignId())
                && campaign.getCurrentChapterId().equals(context.sourceChapterId())
                && campaign.getCurrentRoomId().equals(context.sourceRoomId())
                && room.getDefinition().id().equals(context.sourceRoomId())
                && Objects.equals(room.getDefinition().nextRoomId(), context.nextRoomId())
                && Objects.equals(context.destinationChapterId(), room.getDefinition().nextChapterId() == null
                    ? context.sourceChapterId() : room.getDefinition().nextChapterId());
    }
    public String reason(String itemId) {
        if (!open || !validSource()) return "Cửa hàng hiện không mở.";
        EconomyCatalog.Item item;
        try { item = catalog.item(itemId); } catch (IllegalArgumentException error) { return "Vật phẩm không tồn tại."; }
        if (item.tier() == 1) return "Đồ Đồng là trang bị khởi đầu.";
        if (!item.character().equals("any") && !item.character().equals(campaign.getCharacterId())) return "Không đúng class.";
        if (item.weapon() && item.tier() <= catalog.item(campaign.getWeaponId()).tier()) return "Đã có bậc này/cao hơn.";
        if (item.kind().equals("armor") && item.tier() <= catalog.item(campaign.getArmorId()).tier()) return "Đã có bậc này/cao hơn.";
        if (campaign.getShopStock().getOrDefault(itemId, 0) <= 0) return "Hết hàng trong chương.";
        if (item.potion() && (itemId.equals("hp_potion") ? campaign.getHpPotions() : campaign.getManaPotions()) >= catalog.potionLimit()) return "Đủ 3 bình loại này.";
        if (campaign.getGold() < item.price()) return "Không đủ vàng.";
        return null;
    }
    public synchronized Result purchase(String itemId, long quotedRevision) {
        if (quotedRevision != revision) return new Result(false, "Giao dịch đã đổi. Vui lòng xem lại.");
        String reason = reason(itemId);
        if (reason != null) return new Result(false, reason);
        var item = catalog.item(itemId);
        CampaignSession staged = campaign.fork();
        staged.deductGoldAndStock(itemId, item.price());
        if (item.weapon()) staged.equipPurchasedWeapon(itemId, item.attack(), 0);
        else if (item.kind().equals("armor")) staged.equipPurchasedArmor(itemId, item.armor(), item.resist());
        else staged.addPurchasedPotion(itemId.equals("hp_potion"));
        campaign.adopt(staged); revision++;
        return new Result(true, "Đã mua " + item.name() + ".");
    }
}
