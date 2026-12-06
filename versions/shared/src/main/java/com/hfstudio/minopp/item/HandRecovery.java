package com.hfstudio.minopp.item;

public class HandRecovery {
    public enum Notice {
        FULL, IN_INVENTORY, RECOVERED
    }

    public interface Inventory<S> {
        int size();

        int selected();

        S get(int slot);

        void set(int slot, S stack);

        S cursor();

        void cursor(S stack);

        S empty();

        boolean isEmpty(S stack);

        int count(S stack);

        void count(S stack, int count);

        boolean belongs(S stack);

        boolean valid(S stack);

        S issue();

        void sync();

        void notice(Notice notice);
    }

    private HandRecovery() {
    }

    public static <S> boolean hasItem(Inventory<S> inventory) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            S stack = inventory.get(slot);
            if (inventory.belongs(stack) && inventory.valid(stack)) return true;
        }
        return inventory.belongs(inventory.cursor()) && inventory.valid(inventory.cursor());
    }

    public static <S> boolean recover(Inventory<S> inventory, boolean requested) {
        int selected = inventory.selected();
        boolean selectable = selected >= 0 && selected < inventory.size();
        boolean cursorValid = inventory.belongs(inventory.cursor()) && inventory.valid(inventory.cursor());
        boolean currentValid = !cursorValid && selectable && inventory.belongs(inventory.get(selected))
                && inventory.valid(inventory.get(selected));
        int keep = currentValid ? selected : -1;
        boolean changed = cursorValid && inventory.count(inventory.cursor()) != 1;
        if (changed) inventory.count(inventory.cursor(), 1);
        for (int slot = 0; slot < inventory.size(); slot++) {
            S stack = inventory.get(slot);
            if (!inventory.belongs(stack)) continue;
            if (!cursorValid && (keep < 0 || keep == slot) && inventory.valid(stack)) {
                keep = slot;
                if (inventory.count(stack) != 1) {
                    inventory.count(stack, 1);
                    changed = true;
                }
            } else {
                inventory.set(slot, inventory.empty());
                changed = true;
            }
        }
        if (inventory.belongs(inventory.cursor()) && !cursorValid) {
            inventory.cursor(inventory.empty());
            changed = true;
        }
        boolean issued = false;
        if (keep < 0 && !cursorValid) {
            int empty = selectable && inventory.isEmpty(inventory.get(selected)) ? selected : -1;
            for (int slot = 0; empty < 0 && slot < inventory.size(); slot++)
                if (inventory.isEmpty(inventory.get(slot))) empty = slot;
            if (empty < 0) {
                if (requested) inventory.notice(Notice.FULL);
                if (changed) inventory.sync();
                return false;
            }
            inventory.set(empty, inventory.issue());
            keep = empty;
            issued = changed = true;
        }
        if (requested && keep >= 0 && keep != selected && selectable) {
            if (inventory.isEmpty(inventory.get(selected))) {
                inventory.set(selected, inventory.get(keep));
                inventory.set(keep, inventory.empty());
                changed = true;
            } else inventory.notice(Notice.IN_INVENTORY);
        }
        if (changed) inventory.sync();
        if (issued) inventory.notice(Notice.RECOVERED);
        return true;
    }
}
