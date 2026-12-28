package io.github.neighborsbear.claimsbridge;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Applies the mixins of an optional mod only when that mod is installed. The package name is the mod id. */
public final class ModMixinPlugin implements IMixinConfigPlugin {
    private static final Set<String> OPTIONAL = Set.of("minecolonies", "hotairballoons", "smallships", "shipwright", "icys_better_horses");
    private String root;

    @Override
    public void onLoad(String mixinPackage) {
        root = mixinPackage + ".";
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        String mod = mixin.substring(root.length(), mixin.indexOf('.', root.length()));
        return !OPTIONAL.contains(mod) || LoadingModList.get().getModFileById(mod) != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
