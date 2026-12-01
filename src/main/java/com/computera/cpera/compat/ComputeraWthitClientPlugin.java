package com.computera.cpera.compat;

import com.computera.cpera.block.CabinetBlock;
import com.computera.cpera.block.CrateBlock;
import com.computera.cpera.block.DisplayPanelBlock;
import com.computera.cpera.block.EuAdapterBlock;
import com.computera.cpera.block.LogisticsPortBlock;
import com.computera.cpera.block.PunchMachineBlock;
import com.computera.cpera.block.TerminalBlock;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import net.minecraft.network.chat.Component;

/**
 * Optional WTHIT client plugin rendering live Computera telemetry, loaded via {@code wthit_plugins.json}.
 */
public final class ComputeraWthitClientPlugin implements IWailaClientPlugin {

    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(DeviceComponentProvider.INSTANCE, EuAdapterBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, CabinetBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, LogisticsPortBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, CrateBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, DisplayPanelBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, TerminalBlock.class);
        registrar.body(DeviceComponentProvider.INSTANCE, PunchMachineBlock.class);
    }

    private enum DeviceComponentProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            for (Component line : ComputeraProbeHelper.readBlockLines(accessor.getData().raw())) {
                tooltip.addLine(line);
            }
        }
    }
}
