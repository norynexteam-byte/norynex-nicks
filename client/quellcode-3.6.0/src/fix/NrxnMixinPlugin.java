package com.norynex.invisreveal.fix;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Leitet die Farbkonstanten der alten Menüs über {@link Palette#map(int)} um. */
public final class NrxnMixinPlugin implements IMixinConfigPlugin {
    private static final String PALETTE = "com/norynex/invisreveal/fix/Palette";

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!mixinClassName.endsWith("PaletteTargetsMixin")) return;
        int n = 0;
        for (MethodNode m : targetClass.methods) {
            if (m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof Integer v && Palette.isColorConstant(v)) {
                    m.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, PALETTE, "map", "(I)I", false));
                    n++;
                }
            }
        }
        System.out.println("[NRXN] Farbschema aktiv für " + targetClassName + " (" + n + " Farben)");
    }
}
