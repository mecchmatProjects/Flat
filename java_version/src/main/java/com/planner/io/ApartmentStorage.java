package com.planner.io;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.planner.model.*;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ApartmentStorage {
    private static final Type WALL_LIST = new TypeToken<List<Wall>>() {}.getType();
    private static final Type DOOR_LIST = new TypeToken<List<Door>>() {}.getType();

    private final Gson gson;

    public ApartmentStorage() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(Premise.class, new PremiseAdapter())
                .create();
    }

    public String toJson(Apartment apartment) {
        return gson.toJson(apartment);
    }

    public Apartment fromJson(String json) {
        return gson.fromJson(json, Apartment.class);
    }

    public void saveApartment(Apartment apartment, Path path) throws IOException {
        Files.writeString(path, toJson(apartment));
    }

    public Apartment loadApartment(Path path) throws IOException {
        return fromJson(Files.readString(path));
    }

    public LayoutRequirements loadRequirements(Path path) throws IOException {
        return gson.fromJson(Files.readString(path), LayoutRequirements.class);
    }

    public LayoutRequirements parseRequirements(String json) {
        return gson.fromJson(json, LayoutRequirements.class);
    }

    public String exportProject1Json(Apartment apartment) {
        return gson.toJson(Project1Adapter.exportToProject1(apartment));
    }

    private static class PremiseAdapter implements JsonSerializer<Premise>, JsonDeserializer<Premise> {
        @Override
        public JsonElement serialize(Premise src, Type typeOfSrc, JsonSerializationContext ctx) {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", src.getType());
            obj.addProperty("id", src.getId());
            obj.addProperty("name", src.getName());
            if (src instanceof Room r) {
                obj.addProperty("category", r.getCategory());
            } else if (src instanceof Corridor c) {
                obj.addProperty("minWidth", c.getMinWidth());
            }
            obj.add("walls", ctx.serialize(src.getWalls(), WALL_LIST));
            obj.add("doors", ctx.serialize(src.getDoors(), DOOR_LIST));
            return obj;
        }

        @Override
        public Premise deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx) {
            JsonObject obj = json.getAsJsonObject();
            String type = obj.get("type").getAsString();
            String id = obj.get("id").getAsString();
            String name = obj.get("name").getAsString();
            List<Wall> walls = ctx.deserialize(obj.get("walls"), WALL_LIST);
            List<Door> doors = ctx.deserialize(obj.get("doors"), DOOR_LIST);

            if ("CORRIDOR".equalsIgnoreCase(type)) {
                double minWidth = obj.has("minWidth") ? obj.get("minWidth").getAsDouble() : 1.2;
                return new Corridor(id, name, minWidth, walls, doors);
            }
            String category = obj.has("category") ? obj.get("category").getAsString() : "GENERAL";
            return new Room(id, name, category, walls, doors);
        }
    }
}