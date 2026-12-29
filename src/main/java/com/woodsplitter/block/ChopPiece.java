package com.woodsplitter.block;

import net.minecraft.util.StringRepresentable;

public enum ChopPiece implements StringRepresentable {
    NONE("none"),
    LOG("log"),
    HALF("half");

    private final String name;

    ChopPiece(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
