package com.abdo.tanzeel;

import org.json.JSONObject;

public class Item {
    public static final int QUEUED = 0, RUNNING = 1, DONE = 2, FAILED = 3, CANCELED = 4;
    public String id, url, title, thumb, label, fmt, uri, error;
    public boolean audio, image, m4a;
    public int status;
    public float progress;
    public long eta = -1;
    public long created;
    public int duration;
    public String waitNote;
    public String phase, infoJson;
    /** Subtitle downloads: the language code, its format (srt/vtt/txt), and whether it is auto-generated. */
    public String subs, subsFmt;
    public boolean subsAuto;
    /** The safety net's ready file link: when set, the download is a plain file fetch, no extractor run. */
    public String directUrl;
    /** Live speed text from the extractor ("1.2MiB/s"), and when this item started running. Neither is saved. */
    public String speed;
    public long started;
    public long size = -2;

    JSONObject toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id); o.put("url", url); o.put("title", title); o.put("thumb", thumb);
            o.put("label", label); o.put("fmt", fmt); o.put("info", infoJson); o.put("uri", uri); o.put("error", error);
            o.put("audio", audio); o.put("m4a", m4a); o.put("image", image); o.put("status", status); o.put("progress", progress); o.put("created", created); o.put("duration", duration);
            o.put("subs", subs); o.put("subsFmt", subsFmt); o.put("subsAuto", subsAuto); o.put("direct", directUrl);
            return o;
        } catch (Exception e) { return new JSONObject(); }
    }

    static Item fromJson(JSONObject o) {
        Item i = new Item();
        i.id = o.optString("id"); i.url = o.optString("url"); i.title = o.optString("title");
        i.thumb = o.optString("thumb", null); i.label = o.optString("label"); i.fmt = o.optString("fmt");
        i.uri = o.optString("uri", null); i.infoJson = o.optString("info", null); i.error = o.optString("error", null);
        i.audio = o.optBoolean("audio"); i.m4a = o.optBoolean("m4a"); i.image = o.optBoolean("image"); i.status = o.optInt("status"); i.progress = (float) o.optDouble("progress", 0);
        i.created = o.optLong("created"); i.duration = o.optInt("duration");
        i.subs = o.optString("subs", null); i.subsFmt = o.optString("subsFmt", null); i.subsAuto = o.optBoolean("subsAuto");
        i.directUrl = o.optString("direct", null);
        if (i.status == QUEUED || i.status == RUNNING) { i.status = FAILED; i.error = S.tr("انقطع التنزيل، اضغط إعادة", "Download interrupted, tap Retry"); }
        return i;
    }
}
