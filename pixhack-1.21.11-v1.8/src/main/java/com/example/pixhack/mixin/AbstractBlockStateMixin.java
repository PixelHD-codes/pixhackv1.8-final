package com.example.pixhack.mixin;

import com.example.pixhack.PixHackClient;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class AbstractBlockStateMixin {
    @Shadow
    public abstract Block getBlock();

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void pixhack$hideNonXrayBlocks(CallbackInfoReturnable<BlockRenderType> cir) {
        if (PixHackClient.isPremiumUnlocked && PixHackClient.visualXrayEnabled && !PixHackClient.isXrayVisibleBlock(this.getBlock())) {
            cir.setReturnValue(BlockRenderType.INVISIBLE);
        }
    }

    @Inject(method = "isOpaque", at = @At("HEAD"), cancellable = true)
    private void pixhack$disableFaceCulling(CallbackInfoReturnable<Boolean> cir) {
        if (PixHackClient.isPremiumUnlocked && PixHackClient.visualXrayEnabled && !PixHackClient.isXrayVisibleBlock(this.getBlock())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getLuminance", at = @At("HEAD"), cancellable = true)
    private void pixhack$brightenXrayBlocks(CallbackInfoReturnable<Integer> cir) {
        if (PixHackClient.isPremiumUnlocked && PixHackClient.visualXrayEnabled && PixHackClient.isXrayVisibleBlock(this.getBlock())) {
            cir.setReturnValue(15);
        }
    }
}
