package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

public class JobGUI extends InteractiveCustomUIPage<JobGUI.JobData> {

    public JobGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, JobData.CODEC);
    }

    private static class JobDef {
        String id; String name; String desc; double pay;
        JobDef(String i, String n, String d, double p) { id=i; name=n; desc=d; pay=p; }
    }

    private final List<JobDef> jobs = Arrays.asList(
            new JobDef("Miner",
                    LanguageManager.getRaw("jobs.miner.name"),
                    LanguageManager.getRaw("jobs.miner.desc"),
                    0.10),
            new JobDef("Builder",
                    LanguageManager.getRaw("jobs.builder.name"),
                    LanguageManager.getRaw("jobs.builder.desc"),
                    0.15),
            new JobDef("Explorer",
                    LanguageManager.getRaw("jobs.explorer.name"),
                    LanguageManager.getRaw("jobs.explorer.desc"),
                    0.05)
    );

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/JobPage.ui");

        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.jobs-title"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        List<JobDef> jobs = Arrays.asList(
                new JobDef("Miner",
                        LanguageManager.getRaw("jobs.miner.name"),
                        LanguageManager.getRaw("jobs.miner.desc"),
                        DataManager.getInstance().getJobRate("miner")),
                new JobDef("Builder",
                        LanguageManager.getRaw("jobs.builder.name"),
                        LanguageManager.getRaw("jobs.builder.desc"),
                        DataManager.getInstance().getJobRate("builder")),
                new JobDef("Explorer",
                        LanguageManager.getRaw("jobs.explorer.name"),
                        LanguageManager.getRaw("jobs.explorer.desc"),
                        DataManager.getInstance().getJobRate("explorer"))
        );

        String currentJob = DataManager.getInstance().getUser(playerRef.getUuid().toString()).job;

        for (int i = 0; i < jobs.size(); i++) {
            JobDef job = jobs.get(i);
            String selector = "#JobList[" + i + "]";
            builder.append("#JobList", "Pages/JobEntry.ui");

            builder.set(selector + " #JobName.Text", job.name);
            builder.set(selector + " #JobDesc.Text", job.desc);
            builder.set(selector + " #JobRate.Text", LanguageManager.getRaw("jobs.rate-format", "%price%", String.format("%.2f", job.pay)));

            boolean isCurrent = currentJob.equalsIgnoreCase(job.id);

            if (isCurrent) {
                builder.set(selector + " #SelectButton.Visible", false);
                builder.set(selector + " #SelectedButton.Visible", true);
                builder.set(selector + " #SelectedButton.Text", LanguageManager.getRaw("gui.current"));
            } else {
                builder.set(selector + " #SelectButton.Visible", true);
                builder.set(selector + " #SelectedButton.Visible", false);
                builder.set(selector + " #SelectButton.Text", LanguageManager.getRaw("gui.select"));

                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #SelectButton", EventData.of("JobId", job.id));
            }
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("JobId", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull JobData data) {
        if ("CLOSE".equals(data.jobId)) {
            this.close();
            return;
        }

        if (data.jobId != null) {
            String uuid = playerRef.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);

            user.job = data.jobId;
            DataManager.getInstance().saveUser(uuid);

            playerRef.sendMessage(LanguageManager.getMsg("job.joined", "%job%", data.jobId));

            this.sendUpdate(new UICommandBuilder());
            this.close();
        }
    }

    public static class JobData {
        public String jobId;
        public static final BuilderCodec<JobData> CODEC = BuilderCodec.builder(JobData.class, JobData::new)
                .append(new KeyedCodec<>("JobId", Codec.STRING), (d, v) -> d.jobId = v, d -> d.jobId).add().build();
    }
}