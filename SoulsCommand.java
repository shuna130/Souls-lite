package dev.souls.server;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.souls.SoulsMod;
import dev.souls.common.PlayerData;
import dev.souls.common.Soul;
import dev.souls.common.SoulItem;
import dev.souls.net.Sync;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * /souls give <игроки> <determination|patience|bravery|integrity|perseverance|kindness|justice|all>
 * /souls points <игроки> add|set <число>
 * /souls reset <игроки>
 * Нужны права оператора.
 */
@Mod.EventBusSubscriber(modid = SoulsMod.MODID)
public class SoulsCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        List<String> names = new ArrayList<>();
        for (Soul s : Soul.values()) if (s != Soul.RAINBOW) names.add(s.id);
        names.add("all");
        e.getDispatcher().register(Commands.literal("souls").requires(s -> s.hasPermission(2))
                .then(Commands.literal("give").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("soul", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(names, b))
                                .executes(c -> give(c, StringArgumentType.getString(c, "soul"))))))
                .then(Commands.literal("points").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(-100000, 100000))
                                .executes(c -> points(c, IntegerArgumentType.getInteger(c, "amount"), false))))
                        .then(Commands.literal("set").then(Commands.argument("amount", IntegerArgumentType.integer(0, 100000))
                                .executes(c -> points(c, IntegerArgumentType.getInteger(c, "amount"), true))))))
                .then(Commands.literal("reset").then(Commands.argument("targets", EntityArgument.players()).executes(SoulsCommand::reset))));
    }

    private static int give(CommandContext<CommandSourceStack> c, String id) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        List<Soul> souls = new ArrayList<>();
        for (Soul s : Soul.values()) if (s != Soul.RAINBOW && (id.equals("all") || s.id.equals(id))) souls.add(s);
        if (souls.isEmpty()) { c.getSource().sendFailure(Component.translatable("commands.souls.unknown", id)); return 0; }
        for (ServerPlayer p : targets) for (Soul s : souls) SoulItem.absorb(p, s, true);
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.souls.done", n), true);
        return n;
    }

    private static int points(CommandContext<CommandSourceStack> c, int amount, boolean set) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : targets) {
            PlayerData.setPoints(p, set ? amount : PlayerData.getPoints(p) + amount);
            Sync.send(p);
            p.sendSystemMessage(Component.translatable("commands.souls.points", PlayerData.getPoints(p)));
        }
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.souls.done", n), true);
        return n;
    }

    private static int reset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : targets) {
            p.getPersistentData().putInt("souls_mask", 0);
            PlayerData.setPoints(p, 0);
            PlayerData.setKills(p, 0);
            p.getPersistentData().putIntArray("souls_lv", new int[Soul.COUNT * 3]);
            PlayerData.setLock(p, 0);
            Sync.send(p);
        }
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.souls.done", n), true);
        return n;
    }
}
