package com.reliableplugins.crates.util;

import com.google.gson.*;

import java.lang.reflect.Type;

public class BlockPositionAdapter implements JsonSerializer<BlockPosition>, JsonDeserializer<BlockPosition> {

    @Override
    public JsonElement serialize(BlockPosition src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("x", src.getX());
        jsonObject.addProperty("y", src.getY());
        jsonObject.addProperty("z", src.getZ());
        jsonObject.addProperty("world", src.getWorld());
        return jsonObject;
    }

    @Override
    public BlockPosition deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject jsonObject = json.getAsJsonObject();
        int x = jsonObject.get("x").getAsInt();
        int y = jsonObject.get("y").getAsInt();
        int z = jsonObject.get("z").getAsInt();
        String world = jsonObject.get("world").getAsString();
        return BlockPosition.of(x, y, z, world);
    }
}
