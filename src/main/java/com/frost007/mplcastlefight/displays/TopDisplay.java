package com.frost007.mplcastlefight.displays;

import com.frost007.mplcastlefight.MPLCastleFight;
import it.unimi.dsi.fastutil.Pair;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class TopDisplay {
    private static final int LIMIT = 10;
    private final MPLCastleFight pl;
    private final String type;
    private Location position;
    private TextDisplay title;
    private float horizontalRotation;
    private final List<TextDisplay> displays = new ArrayList<>();
    private final List<Pair<String, Integer>> top = new ArrayList<>();

    public TopDisplay(MPLCastleFight pl, String type, Location position, float horizontalRotation) {
        this.pl = pl;
        this.type = type;
        this.position = position;
        this.horizontalRotation = horizontalRotation;
        spawn();
    }

    private void spawn(){
        checkPreviousSpawned();
        Location pos = position.clone().add(0, 2,0);
        title = (TextDisplay) position.getWorld().spawnEntity(pos, EntityType.TEXT_DISPLAY);
        title.setText(ChatColor.translateAlternateColorCodes('&', pl.getConfig().getString("top."+type+".title", "&fТоп &a"+type)));
        title.setDefaultBackground(true);
        title.getPersistentDataContainer().set(pl.TOP_DISPLAY_TAG, PersistentDataType.STRING, type);
        pos.subtract(0,0.1,0);
        for (int i = 0; i < LIMIT; i++) {
            TextDisplay display = (TextDisplay) position.getWorld().spawnEntity(pos.subtract(0,0.3,0), EntityType.TEXT_DISPLAY);
            display.setDefaultBackground(true);
            display.setText(ChatColor.DARK_GRAY+"Обновление...");
            display.getPersistentDataContainer().set(pl.TOP_DISPLAY_TAG, PersistentDataType.STRING, type);
            displays.add(display);
        }
        updateTransformation();
    }

    public void setHorizontalRotation(float horizontalRotation){
        this.horizontalRotation = horizontalRotation;
        updateTransformation();
    }

    private void updateTransformation(){
        Transformation t = new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(horizontalRotation), 0,1,0), new Vector3f(1), new AxisAngle4f((float) Math.toRadians(0),0,0,0));
        title.setTransformation(t);
        displays.forEach(textDisplay -> textDisplay.setTransformation(t));
    }

    public void setPosition(Location position){
        this.position = position;
        despawn();
        spawn();
    }

    private void checkPreviousSpawned(){
        for (Entity e : position.getNearbyEntitiesByType(TextDisplay.class, 10, 10, 10, entity -> entity.getPersistentDataContainer().getOrDefault(pl.TOP_DISPLAY_TAG, PersistentDataType.STRING, "").equals(type))) {
            e.remove();
        }
    }

    public void triggerUpdate(){
//        pl.getServer().getScheduler().runTaskAsynchronously(pl, () -> {
//            List<Pair<String, Integer>> newTop;
//            try {
//                newTop = pl.mysqlDatabaseManager.getTop(type);
//            } catch (Throwable e) {
//                e.printStackTrace();
//                return;
//            }
//            pl.getServer().getScheduler().runTask(pl, () -> updateTopValues(newTop));
//        });
    }

    private void updateTopValues(List<Pair<String, Integer>> newTop){
        top.clear();
        top.addAll(newTop);
        for (int i = 0; i < displays.size(); i++) {
            TextDisplay textDisplay = displays.get(i);
            if(top.size()<i+1) {
                textDisplay.setText(ChatColor.WHITE+""+(i+1)+". "+ChatColor.GRAY+" ??? ");
            } else {
                Pair<String, Integer> pair = top.get(i);
                textDisplay.setText(ChatColor.YELLOW+""+(i+1)+". "+ChatColor.WHITE+pair.left()+"   "+pair.right());
            }
        }
    }

    public void despawn(){
        if(title!=null) title.remove();
        displays.forEach(Entity::remove);
        displays.clear();
    }

    public String getType() {
        return type;
    }

    public Location getPosition() {
        return position;
    }

    public float getHorizontalRotation() {
        return horizontalRotation;
    }
}
