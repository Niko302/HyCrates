package com.reliableplugins.crates.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.joml.Vector3i;

import java.util.Objects;


public final class BlockPosition {

    public static BlockPosition deserialize(JsonElement element) {
        JsonObject object = element.getAsJsonObject();

        int x = object.get("x").getAsInt();
        int y = object.get("y").getAsInt();
        int z = object.get("z").getAsInt();
        String world = object.get("world").getAsString();

        return of(x, y, z, world);
    }

    public static BlockPosition of(int x, int y, int z, String world) {
        Objects.requireNonNull(world, "world");
        return new BlockPosition(x, y, z, world);
    }

    public static BlockPosition of(Vector3i vec, String world) {
        Objects.requireNonNull(vec, "vec");
        Objects.requireNonNull(world, "world");
        return of(vec.x, vec.y, vec.z, world);
    }

    private final int x;
    private final int y;
    private final int z;
    private final String world;

    private BlockPosition(int x, int y, int z, String world) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public int getZ() {
        return this.z;
    }

    public String getWorld() {
        return this.world;
    }

    public Vector3i toVector() {
        return new Vector3i(this.x, this.y, this.z);
    }

    public BlockPosition add(Vector3i vec) {
        Objects.requireNonNull(vec, "vec");
        return add(vec.x, vec.y, vec.z);
    }

    public BlockPosition add(int x, int y, int z) {
        return BlockPosition.of(this.x + x, this.y + y, this.z + z, this.world);
    }

    public BlockPosition subtract(Vector3i vec) {
        Objects.requireNonNull(vec, "vec");
        return subtract(vec.x, vec.y, vec.z);
    }

    public BlockPosition subtract(int x, int y, int z) {
        return add(-x, -y, -z);
    }

    public JsonObject serialize() {
        JsonObject o = new JsonObject();
        o.addProperty("x", this.x);
        o.addProperty("y", this.y);
        o.addProperty("z", this.z);
        o.addProperty("world", this.world);
        return o;
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof BlockPosition)) return false;
        BlockPosition other = (BlockPosition) o;
        return this.x == other.x &&
                this.y == other.y &&
                this.z == other.z &&
                this.world.equals(other.world);
    }

    @Override
    public int hashCode() {
        int PRIME = 59;
        int result = 1;
        result = result * PRIME + this.x;
        result = result * PRIME + this.y;
        result = result * PRIME + this.z;
        result = result * PRIME + this.world.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "BlockPosition(x=" + this.x +
                ", y=" + this.y +
                ", z=" + this.z +
                ", world=" + this.world + ")";
    }
}