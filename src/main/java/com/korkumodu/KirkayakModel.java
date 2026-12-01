package com.korkumodu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Kırkayak modeli. Birim: 1 piksel = 1/16 blok (renderer 2 kat büyütür).
 * Yapı: bir kafa (anten ve çeneli), altı çift bacaklı, sırayla küçülen 10 gövde halkası.
 * Gövde halkaları dalga gibi kıvrılır, bacaklar yürürken sırayla açılıp kapanır.
 */
public class KirkayakModel extends EntityModel<Kirkayak> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation("korkumodu", "kirkayak"), "main");

    /** Gövde halkası sayısı. */
    static final int HALKA = 10;

    private final ModelPart kok;
    private final ModelPart kafa;
    private final ModelPart[] halka = new ModelPart[HALKA];
    private final ModelPart[] sol = new ModelPart[HALKA];
    private final ModelPart[] sag = new ModelPart[HALKA];

    public KirkayakModel(ModelPart kok) {
        this.kok = kok;
        this.kafa = kok.getChild("kafa");
        for (int i = 0; i < HALKA; i++) {
            halka[i] = kok.getChild("h" + i);
            sol[i] = halka[i].getChild("solUst");
            sag[i] = halka[i].getChild("sagUst");
        }
    }

    /** Gövde halkasının genişliği/yüksekliği: baştan kuyruğa doğru incelir (6 -> 4.2). */
    static float halkaBoyu(int i) {
        return 6.0f - i * 0.2f;
    }

    /** Gövde halkasının z konumu: kafanın arkasından başlar, 3.5 piksel aralıkla dizilir. */
    static float halkaZ(int i) {
        return -1.0f + i * 3.5f;
    }

    public static LayerDefinition katmanTanimi() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition kok = mesh.getRoot();

        // Kafa: 6x5x6, öne doğru (-z) bakar. Ön yüzde kırmızı gözler (doku).
        PartDefinition kafa = kok.addOrReplaceChild("kafa",
                CubeListBuilder.create().texOffs(0, 24)
                        .addBox(-3.0f, -2.5f, -3.0f, 6.0f, 5.0f, 6.0f),
                PartPose.offset(0.0f, 19.5f, -6.0f));
        kafa.addOrReplaceChild("antenSol",
                CubeListBuilder.create().texOffs(30, 40)
                        .addBox(-2.5f, -3.0f, -9.0f, 0.5f, 0.5f, 6.0f), PartPose.ZERO);
        kafa.addOrReplaceChild("antenSag",
                CubeListBuilder.create().texOffs(30, 40)
                        .addBox(2.0f, -3.0f, -9.0f, 0.5f, 0.5f, 6.0f), PartPose.ZERO);
        kafa.addOrReplaceChild("cenetSol",
                CubeListBuilder.create().texOffs(30, 44)
                        .addBox(-2.0f, -0.5f, -5.0f, 1.0f, 1.5f, 2.0f), PartPose.ZERO);
        kafa.addOrReplaceChild("cenetSag",
                CubeListBuilder.create().texOffs(30, 44)
                        .addBox(1.0f, -0.5f, -5.0f, 1.0f, 1.5f, 2.0f), PartPose.ZERO);

        // Gövde halkaları: her biri bir kutu, iki yanında bacak zinciri.
        // Bacak: üst kısım yatay (3 piksel), alt kısım aşağı sarkar ve zemine (y=24) değer.
        for (int i = 0; i < HALKA; i++) {
            float boy = halkaBoyu(i);
            float yar = boy / 2.0f;
            PartDefinition h = kok.addOrReplaceChild("h" + i,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-yar, -yar, -2.0f, boy, boy, 4.0f),
                    PartPose.offset(0.0f, 20.5f, halkaZ(i)));

            PartDefinition su = h.addOrReplaceChild("solUst",
                    CubeListBuilder.create().texOffs(0, 40)
                            .addBox(yar, -0.5f, -0.5f, 3.0f, 1.0f, 1.0f), PartPose.ZERO);
            su.addOrReplaceChild("solAlt",
                    CubeListBuilder.create().texOffs(0, 40)
                            .addBox(-0.5f, 0.0f, -0.5f, 1.0f, 3.5f, 1.0f),
                    PartPose.offset(3.0f + yar, 0.0f, 0.0f));

            PartDefinition sa = h.addOrReplaceChild("sagUst",
                    CubeListBuilder.create().texOffs(0, 40)
                            .addBox(-yar - 3.0f, -0.5f, -0.5f, 3.0f, 1.0f, 1.0f), PartPose.ZERO);
            sa.addOrReplaceChild("sagAlt",
                    CubeListBuilder.create().texOffs(0, 40)
                            .addBox(-0.5f, 0.0f, -0.5f, 1.0f, 3.5f, 1.0f),
                    PartPose.offset(-3.0f - yar, 0.0f, 0.0f));
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Kirkayak k, float yuruyus, float yuruyusGenlik, float yas,
                          float basYaw, float basPitch) {
        // Hareket yokken bacaklar hafifçe kıpırdar; yürürken tam açılıp kapanır
        float genlik = Mth.clamp(yuruyusGenlik * 2.0f, 0.15f, 1.0f);

        kafa.yRot = basYaw * Mth.DEG_TO_RAD * 0.5f;
        kafa.xRot = basPitch * Mth.DEG_TO_RAD * 0.5f;

        for (int i = 0; i < HALKA; i++) {
            // Dalga gövdeden kuyruğa doğru ilerler: kıvrılma
            float dalga = yas * 0.25f - i * 0.55f;
            halka[i].x = Mth.sin(dalga) * 1.2f;
            halka[i].yRot = Mth.cos(dalga) * 0.15f;

            // Bacaklar sırayla (sol-sağ karşılıklı) öne-arkaya açılır
            float adim = yuruyus * 1.2f + i * 0.9f;
            sol[i].yRot = Mth.sin(adim) * 0.45f * genlik;
            sag[i].yRot = Mth.sin(adim + Mth.PI) * 0.45f * genlik;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int isik, int overlay,
                               float r, float g, float b, float a) {
        kok.render(ps, vc, isik, overlay, r, g, b, a);
    }
}
