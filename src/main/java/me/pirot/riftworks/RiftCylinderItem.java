package me.pirot.riftworks;

import net.minecraft.world.item.Item;

public final class RiftCylinderItem extends Item {
    public final Realm realm;

    public RiftCylinderItem(Realm realm) {
        super(new Properties().stacksTo(1));
        this.realm = realm;
    }
}
