package com.abdo.tanzeel;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import androidx.appcompat.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class PlayAdapter extends RecyclerView.Adapter<PlayAdapter.VH> {
    private List<Item> data = new ArrayList<>();

    void set(List<Item> d) { data = d; notifyDataSetChanged(); }
    @Override public int getItemCount() { return data.size(); }

    @Override public VH onCreateViewHolder(ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_play, p, false));
    }

    static long sizeOf(Context c, Item it) {
        if (it.size != -2) return it.size;
        long s = -1;
        try (Cursor cu = c.getContentResolver().query(Uri.parse(it.uri), new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cu != null && cu.moveToFirst()) s = cu.getLong(0);
        } catch (Exception ignored) {}
        it.size = s;
        return s;
    }

    static String fmtSize(long b) {
        if (b < 0) return "";
        if (b < 1024 * 1024) return (b / 1024) + " KB";
        if (b < 1024L * 1024 * 1024) return String.format("%.1f MB", b / 1048576.0);
        return String.format("%.2f GB", b / 1073741824.0);
    }

    static void play(Context c, Item it) {
        if (it.subs != null) { openText(c, it); return; }   // a subtitle file is text, not media
        c.startActivity(new Intent(c, PlayerActivity.class).putExtra("uri", it.uri).putExtra("title", it.title)
                .putExtra("audio", it.audio).putExtra("image", it.image).putExtra("thumb", it.thumb));
    }

    /** Subtitles open in any text viewer the phone has, never in the media player. */
    static void openText(Context c, Item it) {
        try {
            Uri u = Uri.parse(it.uri);
            String type = c.getContentResolver().getType(u);
            if (type == null) type = "text/plain";
            Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, type)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(c, S.tr("لا يوجد تطبيق يعرض ملفات النص", "No app on the phone can show text files"), Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onBindViewHolder(VH h, int pos) {
        Item it = data.get(pos);
        Context c = h.itemView.getContext();
        h.title.setText(it.title);
        Images.load(it.thumb, h.thumb);
        boolean isSubs = it.subs != null;
        String dur = !isSubs && it.duration > 0 ? (it.duration >= 3600 ? String.format("%d:%02d:%02d", it.duration / 3600, (it.duration % 3600) / 60, it.duration % 60) : String.format("%d:%02d", it.duration / 60, it.duration % 60)) : "";
        String sz = fmtSize(sizeOf(c, it));
        String sub = dur.isEmpty() ? sz : (sz.isEmpty() ? dur : dur + "  •  " + sz);
        String kind = it.image ? S.tr("صورة", "Photo")
                : isSubs ? S.tr("ترجمة", "Subtitle")
                : it.audio ? (it.m4a ? S.tr("صوت", "Audio") : "MP3")
                : S.tr("فيديو", "Video");
        h.sub.setText((kind.isEmpty() ? "" : kind + "  •  ") + sub);
        h.itemView.setOnClickListener(v -> play(c, it));
        h.more.setOnClickListener(v -> {
            PopupMenu pm = new PopupMenu(c, v);
            pm.getMenu().add(0, 1, 0, S.tr("فتح", "Open"));
            pm.getMenu().add(0, 2, 1, S.tr("مشاركة", "Share"));
            pm.getMenu().add(0, 3, 2, S.tr("حذف", "Delete"));
            pm.setOnMenuItemClickListener(m -> {
                if (m.getItemId() == 1) play(c, it);
                else if (m.getItemId() == 2) share(c, it);
                else confirmDelete(c, it);
                return true;
            });
            pm.show();
        });
    }

    static void share(Context c, Item it) {
        try {
            Uri u = Uri.parse(it.uri);
            Intent i = new Intent(Intent.ACTION_SEND).setType(c.getContentResolver().getType(u)).putExtra(Intent.EXTRA_STREAM, u)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) { Toast.makeText(c, S.tr("تعذّرت المشاركة", "Could not share"), Toast.LENGTH_SHORT).show(); }
    }

    static void confirmDelete(Context c, Item it) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(c).setMessage(S.tr("حذف الملف من الجهاز؟", "Delete the file from the phone?"))
                .setPositiveButton(S.tr("حذف", "Delete"), (d, w) -> {
                    try { c.getContentResolver().delete(Uri.parse(it.uri), null, null); }
                    catch (Exception e) { Toast.makeText(c, S.tr("تعذّر حذف الملف، احذفه من تطبيق الملفات", "Could not delete the file, remove it in your Files app"), Toast.LENGTH_LONG).show(); }
                    Store.remove(it);
                })
                .setNegativeButton(S.tr("إلغاء", "Cancel"), null).show();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView thumb; TextView title, sub; ImageButton more;
        VH(View v) {
            super(v);
            thumb = v.findViewById(R.id.ivThumb); title = v.findViewById(R.id.tvTitle);
            sub = v.findViewById(R.id.tvSub); more = v.findViewById(R.id.btnMore);
        }
    }
}
