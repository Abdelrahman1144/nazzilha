package com.abdo.tanzeel;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

public class Adapter extends RecyclerView.Adapter<Adapter.VH> {
    private List<Item> data = new ArrayList<>();

    void set(List<Item> d) { data = d; notifyDataSetChanged(); }
    @Override public int getItemCount() { return data.size(); }

    @Override public VH onCreateViewHolder(ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_download, p, false));
    }

    @Override public void onBindViewHolder(VH h, int pos) {
        Item it = data.get(pos);
        Context c = h.itemView.getContext();
        h.title.setText(it.title);
        Images.load(it.thumb, h.thumb);
        h.prog.setVisibility(View.GONE);
        String label = it.label == null ? "" : it.label;
        switch (it.status) {
            case Item.QUEUED:
                h.status.setText(label + " • " + (it.waitNote == null ? S.tr("في الانتظار", "Queued") : it.waitNote));
                h.prog.setVisibility(View.VISIBLE); h.prog.setIndeterminate(true);
                h.act.setText(R.string.cancel); h.act.setOnClickListener(v -> DownloadService.cancel(c, it.id));
                break;
            case Item.RUNNING:
                h.prog.setVisibility(View.VISIBLE);
                boolean ind = it.progress <= 0;
                h.prog.setIndeterminate(ind);
                if (!ind) h.prog.setProgress((int) (it.progress * 10));
                String eta = it.eta > 0 ? " • " + S.tr("باقي ", "left ") + fmtEta(it.eta) : "";
                String step = it.phase == null ? S.tr("جاري التجهيز", "Preparing") : it.phase;
                // while it is still preparing, show the seconds ticking so the wait is visible
                if (ind && it.started > 0) {
                    long sec = (System.currentTimeMillis() - it.started) / 1000;
                    if (sec > 1) step = step + " " + sec + S.tr(" ث", "s");
                }
                String speed = it.speed == null ? "" : " • " + it.speed;
                h.status.setText(label + " • " + step + (ind ? "" : " • " + String.format("%.0f%%", it.progress)) + speed + eta);
                h.act.setText(R.string.cancel); h.act.setOnClickListener(v -> DownloadService.cancel(c, it.id));
                break;
            case Item.DONE:
                h.status.setText(label + " • " + S.tr("اكتمل", "Done"));
                h.act.setText(R.string.open);
                h.act.setOnClickListener(v -> PlayAdapter.play(c, it));
                break;
            case Item.CANCELED:
                h.status.setText(label + " • " + S.tr("أُلغي", "Canceled"));
                h.act.setText(R.string.retry); h.act.setOnClickListener(v -> MainActivity.retry(c, it));
                break;
            default:
                h.status.setText(it.error == null ? S.tr("فشل", "Failed") : it.error);
                h.act.setText(R.string.retry); h.act.setOnClickListener(v -> MainActivity.retry(c, it));
        }
        boolean active = it.status == Item.QUEUED || it.status == Item.RUNNING;
        h.del.setVisibility(active ? View.GONE : View.VISIBLE);
        h.del.setOnClickListener(v -> Store.remove(it));
    }

    static String fmtEta(long s) {
        if (s < 60) return s + S.tr(" ث", "s");
        if (s < 3600) return (s / 60) + S.tr(" د", "m");
        return (s / 3600) + S.tr(" س ", "h ") + ((s % 3600) / 60) + S.tr(" د", "m");
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView thumb; TextView title, status; ProgressBar prog; MaterialButton act, del;
        VH(View v) {
            super(v);
            thumb = v.findViewById(R.id.ivThumb); title = v.findViewById(R.id.tvTitle);
            status = v.findViewById(R.id.tvStatus); prog = v.findViewById(R.id.prog);
            act = v.findViewById(R.id.btnAct); del = v.findViewById(R.id.btnDel);
        }
    }
}
