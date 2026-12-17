/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class GuideContent {
    private static Line title(String s) {
        return new Line(Kind.TITLE, (Component)Component.m_237113_((String)s));
    }

    private static Line head(String s) {
        return new Line(Kind.HEADING, (Component)Component.m_237113_((String)s));
    }

    private static Line body(Object ... parts) {
        return new Line(Kind.BODY, GuideContent.join(parts));
    }

    private static Line bullet(Object ... parts) {
        return new Line(Kind.BULLET, GuideContent.join(parts));
    }

    private static Line note(Object ... parts) {
        return new Line(Kind.NOTE, GuideContent.join(parts));
    }

    private static Line gap() {
        return new Line(Kind.SPACER, (Component)Component.m_237119_());
    }

    private static Component b(String s) {
        return Component.m_237113_((String)s).m_130940_(ChatFormatting.BOLD);
    }

    private static Component cmd(String s) {
        return Component.m_237113_((String)s).m_130940_(ChatFormatting.AQUA);
    }

    private static Component join(Object ... parts) {
        MutableComponent out = Component.m_237119_();
        for (Object p : parts) {
            MutableComponent mutableComponent;
            if (p instanceof Component) {
                Component c = (Component)p;
                mutableComponent = c;
            } else {
                mutableComponent = Component.m_237113_((String)String.valueOf(p));
            }
            out = out.m_7220_((Component)mutableComponent);
        }
        return out;
    }

    public static List<Section> sections(boolean creative) {
        ArrayList<Section> out = new ArrayList<Section>();
        out.add(GuideContent.welcome());
        out.add(GuideContent.villages());
        out.add(GuideContent.ledger());
        out.add(GuideContent.people());
        out.add(GuideContent.food());
        out.add(GuideContent.money());
        out.add(GuideContent.soldiers());
        out.add(GuideContent.smiths());
        out.add(GuideContent.joining());
        out.add(GuideContent.diplomacy());
        out.add(GuideContent.war());
        out.add(GuideContent.ownFaction());
        out.add(GuideContent.map());
        out.add(GuideContent.compatibility());
        if (creative) {
            out.add(GuideContent.commands());
        }
        return out;
    }

    private static Section welcome() {
        return new Section("Welcome", List.of(GuideContent.title("Living Villages"), GuideContent.body("The villages around you are not scenery. Each one grows its own people, trains its own soldiers, raises its own buildings and picks its own fights. All of it happens whether or not anybody is there to watch."), GuideContent.gap(), GuideContent.head("Life goes on without you"), GuideContent.body("Ride away from a village and it does not pause. Its fields are still worked, its taxes still collected, its smith still at his anvil. Come back an hour later and you will find new houses, new faces, and soldiers who were not there when you left."), GuideContent.body("A village you have never visited is living the same life, on the same clock, as the one outside your door. Nothing waits for an audience."), GuideContent.gap(), GuideContent.note("So the kingdom you find in the far hills is as old and as developed as the one you grew up beside. There are no quiet corners of this world.")));
    }

    private static Section villages() {
        return new Section("Villages", List.of(GuideContent.title("How a village lives"), GuideContent.body("Villages generate naturally as you explore, in place of vanilla ones. Each begins as a town hall, a house and a handful of people, and builds outward from there."), GuideContent.gap(), GuideContent.head("The cycle"), GuideContent.bullet("Its people pay ", GuideContent.b("taxes"), " into a treasury."), GuideContent.bullet("The treasury pays for ", GuideContent.b("new buildings"), " and ", GuideContent.b("new soldiers"), "."), GuideContent.bullet("Houses add ", GuideContent.b("beds"), ", and beds are what let more people move in."), GuideContent.bullet("More people means more taxes, and round it goes."), GuideContent.gap(), GuideContent.head("Why one might stop growing"), GuideContent.body("A village that seems frozen is usually doing one of three perfectly sensible things."), GuideContent.bullet("Saving up for a building it cannot yet afford."), GuideContent.bullet("Sitting full, with every bed taken and nothing queued."), GuideContent.bullet("Out of room, because the ground around it will not take another house."), GuideContent.gap(), GuideContent.note("The Construction tab of its ledger says which of the three it is, in plain words.")));
    }

    private static Section ledger() {
        return new Section("The Ledger", List.of(GuideContent.title("Reading a village"), GuideContent.body("Every village keeps a ledger, and it is the best way to understand what one is doing. It updates live."), GuideContent.gap(), GuideContent.head("Opening it"), GuideContent.bullet("Right-click the ", GuideContent.b("lectern"), " at the centre of any town hall."), GuideContent.bullet("Or stand inside a village and type ", GuideContent.cmd("/rvvillage"), "."), GuideContent.gap(), GuideContent.head("What the tabs show"), GuideContent.bullet(GuideContent.b("Overview"), ": every village of the faction, and which is the capital."), GuideContent.bullet(GuideContent.b("Resources"), ": treasury, stores, and what its workers produce."), GuideContent.bullet(GuideContent.b("Taxes"), ": who pays what, and when the next collection falls."), GuideContent.bullet(GuideContent.b("Construction"), ": what is being built, what it costs, and what is holding it up."), GuideContent.bullet(GuideContent.b("Population"), ": people, beds, and the countdown to the next arrivals."), GuideContent.bullet(GuideContent.b("Roster"), ": the army, by command, with each soldier's level and kit."), GuideContent.bullet(GuideContent.b("Employment"), ": the villagers who hold jobs, and their rank."), GuideContent.bullet(GuideContent.b("Diplomacy"), ": who you stand with, past battles, and where to declare a war."), GuideContent.bullet(GuideContent.b("Hiring"), ": buy troops of your own."), GuideContent.gap(), GuideContent.note("Diplomacy and Hiring are for members only. Join a village and they unlock.")));
    }

    private static Section people() {
        return new Section("People", List.of(GuideContent.title("Population and housing"), GuideContent.body("Everyone in a village needs a bed, and beds only come from houses. That single rule is what bounds how large a village can ever become."), GuideContent.gap(), GuideContent.head("How they arrive"), GuideContent.body("Every few minutes a village gains villagers, up to its free beds. Some of those villagers are then trained into soldiers, if it can afford them and the garrison is below its share of the housing."), GuideContent.gap(), GuideContent.head("Two kinds of villager"), GuideContent.bullet(GuideContent.b("Spare"), " villagers can be trained into soldiers or given a job."), GuideContent.bullet(GuideContent.b("Employed"), " villagers work a farm, a butcher, a mine or a forge. They are never conscripted, because taking the farmer would starve the place."), GuideContent.gap(), GuideContent.head("Houses grow too"), GuideContent.body("Once a village has spread as far as it can, it starts rebuilding its houses larger, so the same ground sleeps more people.")));
    }

    private static Section food() {
        return new Section("Food & Work", List.of(GuideContent.title("Feeding an army"), GuideContent.body("Food is not currency. It is what keeps soldiers alive. A fed soldier heals, and healing mid-battle is often the difference between holding a village and losing it."), GuideContent.gap(), GuideContent.head("Who makes it"), GuideContent.bullet("A ", GuideContent.b("farm"), " employs a villager who harvests bread on a timer."), GuideContent.bullet("A ", GuideContent.b("butcher"), " employs one who produces meat, and at the top of his trade, ", GuideContent.b("leather"), ". He is the only source of it."), GuideContent.gap(), GuideContent.head("They get better"), GuideContent.body("A worker rises from Novice to Master as he works, and produces more at every rank. A Master butcher is a milestone, because he is what makes an armoury possible."), GuideContent.gap(), GuideContent.head("Working hours"), GuideContent.body("Work stops at dusk and resumes at dawn, and stops entirely while the village is under attack. Timers hold their place rather than resetting."), GuideContent.note("All of this happens whether you are watching or not. If a village was unloaded, the food it made is handed out the moment you arrive.")));
    }

    private static Section money() {
        return new Section("Economy", List.of(GuideContent.title("Emeralds"), GuideContent.body("Emeralds are the only currency a village has, and taxes are the only way it earns them."), GuideContent.gap(), GuideContent.head("Taxes"), GuideContent.body("Every so often the populace pays up. A villager with a job pays far more than one without, and pays more again as he rises through his trade. A village grows rich by employing people, not merely by housing them."), GuideContent.gap(), GuideContent.head("What it buys"), GuideContent.bullet(GuideContent.b("Soldiers"), ", each type at its own price. Cavalry are dear."), GuideContent.bullet(GuideContent.b("Buildings"), ", paid for in full ", GuideContent.b("before"), " work begins, along with the land they will stand on."), GuideContent.gap(), GuideContent.head("Wealth has a ceiling"), GuideContent.body("A treasury can only hold so much. A village sitting on a full one has nothing left to buy, stops collecting tax, and its people work the faster for being left alone.")));
    }

    private static Section soldiers() {
        return new Section("Soldiers", List.of(GuideContent.title("The army"), GuideContent.body("A village trains a mix of troops: footmen, shieldmen, archers, crossbowmen and cavalry. The mix is weighted, so the expensive riders turn up rarely."), GuideContent.gap(), GuideContent.head("Command"), GuideContent.bullet("Every village has a ", GuideContent.b("King"), ", its leader, better armoured and better trained."), GuideContent.bullet("As the army grows, soldiers are commissioned ", GuideContent.b("Royal Guards"), ", each with a small party of his own."), GuideContent.bullet("Parties patrol the village between the buildings, following the roads."), GuideContent.gap(), GuideContent.head("Experience"), GuideContent.body("Every soldier carries ", GuideContent.b("his own"), " experience. He earns a little simply for serving, much more for a kill, and most of all for coming through a siege."), GuideContent.body("Rank gets harder to earn as it rises. Climbing from level 10 to 20 takes twice as long as reaching 10 in the first place, so a veteran is genuinely rare and worth protecting."), GuideContent.gap(), GuideContent.note("Soldiers left in peace still improve, only slowly. An army that campaigns outgrows a garrison that does not.")));
    }

    private static Section smiths() {
        return new Section("Armouries", List.of(GuideContent.title("Arming a village"), GuideContent.body("A village does not start well armed. It has to build up to it, and the chain is long on purpose."), GuideContent.gap(), GuideContent.head("The chain"), GuideContent.bullet("A ", GuideContent.b("butcher"), " trained to Master starts producing leather."), GuideContent.bullet("That leather lets the village build an ", GuideContent.b("armour smith"), " and employ an Armourer."), GuideContent.bullet("Once a smith stands, the village can sink a ", GuideContent.b("mine"), " for ore."), GuideContent.bullet("Ore feeds a ", GuideContent.b("weapon smith"), " as well as the armourer."), GuideContent.gap(), GuideContent.head("Who gets armoured first"), GuideContent.body("The Armourer works by merit. The King first, then the oldest guard, then the youngest, then the highest-level soldier still unarmoured. A set is only started when there is somebody worth giving it to."), GuideContent.gap(), GuideContent.head("Looted gear"), GuideContent.body("Soldiers will pick things up off a battlefield. What they keep depends on what you have installed."), GuideContent.bullet("Ordinarily the piece is theirs to keep, exactly as they found it. Only its ", GuideContent.b("trim"), " changes, into your own colours, the same way a captured shield is repainted."), GuideContent.bullet("With Epic Knights, where a set is the badge of a troop type, the piece is re-made into the kit that soldier's sort wears. The original goes into his pack."), GuideContent.gap(), GuideContent.head("Your colours"), GuideContent.body("Every faction wears an armour trim of its own: the metal nearest its banner colour, in a pattern no other faction of that colour uses. Two armies in a field are told apart at a glance, and a village taken in war is re-trimmed into its new owner's colours.")));
    }

    private static Section joining() {
        return new Section("Joining", List.of(GuideContent.title("Becoming a member"), GuideContent.body("You can join any village and make its faction your own."), GuideContent.gap(), GuideContent.head("How"), GuideContent.bullet("Stand in the town hall and say ", GuideContent.b("\"I would like to join your army\""), " in chat."), GuideContent.bullet("Or type ", GuideContent.cmd("/rvjoin"), " while inside the village."), GuideContent.gap(), GuideContent.head("What it gets you"), GuideContent.bullet("The Diplomacy and Hiring tabs of its ledger."), GuideContent.bullet("The right to declare war on its behalf."), GuideContent.bullet("A call to arms when one of your villages is attacked."), GuideContent.gap(), GuideContent.note("A village you have joined behaves exactly like any other. It still runs itself, and still goes quiet when everybody walks away.")));
    }

    private static Section diplomacy() {
        return new Section("Relations", List.of(GuideContent.title("Who likes whom"), GuideContent.body("Every faction has an opinion of every other, and it is not arbitrary. Open a ledger you are a member of and go to ", GuideContent.b("Diplomacy"), ". Each faction you know of is listed with its banner, where it stands with you, and both sides' scores. Click one to see exactly why."), GuideContent.gap(), GuideContent.head("What sours a relationship"), GuideContent.bullet(GuideContent.b("Broke their alliance"), ", the worst mark of all, for attacking somebody who had agreed to stand with them."), GuideContent.bullet(GuideContent.b("Bordering territory"), ", because two claims that share a fence rub against each other in a way distance alone does not measure."), GuideContent.bullet(GuideContent.b("Close borders"), ", because neighbours crowd one another."), GuideContent.bullet(GuideContent.b("Recently attacked"), ", because blood is not forgotten quickly."), GuideContent.bullet(GuideContent.b("Old wounds"), ", for a village they once took from you."), GuideContent.bullet(GuideContent.b("Ready to expand"), ", when a full and prosperous neighbour starts wanting land."), GuideContent.bullet(GuideContent.b("Maxed out claim"), ", when they have nowhere left to grow but outward."), GuideContent.bullet(GuideContent.b("A growing threat"), ", for an army much larger than your own."), GuideContent.gap(), GuideContent.head("What mends one"), GuideContent.bullet(GuideContent.b("Long peace"), ", which counts for every pair and slowly warms the longest-settled."), GuideContent.bullet(GuideContent.b("A common greater threat"), ", when both look at the same neighbour and see the same problem."), GuideContent.bullet(GuideContent.b("Far borders"), ", since distance is the oldest peacemaker."), GuideContent.bullet(GuideContent.b("A common enemy"), ", because nothing unites like somebody else."), GuideContent.bullet(GuideContent.b("Shared struggle"), ", when both of you were beaten by the same faction."), GuideContent.bullet(GuideContent.b("Non-threatening"), ", for a neighbour too small to fear."), GuideContent.bullet(GuideContent.b("Needing aid"), ", for one that has just lost a war or is fighting somebody else. A faction with its hands full draws sympathy rather than ambition."), GuideContent.gap(), GuideContent.head("Where it leads"), GuideContent.bullet("Warm on ", GuideContent.b("both"), " sides and the two may become ", GuideContent.b("allies"), ". An ally is bound to it: when one is attacked, the other marches."), GuideContent.bullet("Cold enough and a faction is declared an ", GuideContent.b("enemy"), ", which is what lets it start planning a war on you."), GuideContent.bullet("Let the feeling fade back to nothing and both return to ", GuideContent.b("neutral"), "."), GuideContent.gap(), GuideContent.note("Villages of one realm have no scores with each other. They already answer to the same crown, so there is nothing to negotiate."), GuideContent.gap(), GuideContent.note("These are the same relations Recruits itself uses, so an enemy fights you on sight and an ally will not.")));
    }

    private static Section war() {
        return new Section("War", List.of(GuideContent.title("Sieges"), GuideContent.body("Villages go to war on their own, and you can start one yourself."), GuideContent.gap(), GuideContent.head("Declaring"), GuideContent.bullet("Open a ledger you are a member of, go to ", GuideContent.b("Diplomacy"), ", and use ", GuideContent.b("Request War"), "."), GuideContent.bullet("Choose which of your command groups march, and which of your villages send help."), GuideContent.bullet("A village needs a real garrison before it may attack at all."), GuideContent.gap(), GuideContent.head("The fight"), GuideContent.body("Attackers muster outside the defender's territory and advance on the town hall. You are given a minute to join. Accept and you are teleported in with your troops."), GuideContent.body("A siege is won by taking the town hall's ground, or by killing every last defender."), GuideContent.gap(), GuideContent.head("Afterwards"), GuideContent.bullet("Win, and the village joins your faction with its people and its treasury."), GuideContent.bullet("You are asked whether to teleport home, and whether to leave troops holding it."), GuideContent.bullet("Lose, and your survivors are sent home. The attacker must wait before trying again."), GuideContent.gap(), GuideContent.note("A war nobody attends is still fought. It plays out on the same clock and is settled by the strength of the two sides. Turn up and it becomes a real battle instead.")));
    }

    private static Section ownFaction() {
        return new Section("Your Faction", List.of(GuideContent.title("Founding your own"), GuideContent.body("Create a faction through Recruits' own menu and this mod will hand you a ", GuideContent.b("Ledger"), ", a lectern that is the seat of your realm."), GuideContent.gap(), GuideContent.head("The Ledger"), GuideContent.bullet("Place it inside your claimed land. Where you put it is where your faction lives."), GuideContent.bullet("Right-click it to open your faction's screen."), GuideContent.bullet("Only you can break it, and nothing can blow it up."), GuideContent.gap(), GuideContent.head("Growing"), GuideContent.body("Your faction has no village of its own. It grows by ", GuideContent.b("conquest"), ". Every village you take joins you, keeps running itself, and starts paying into your realm."), GuideContent.gap(), GuideContent.note("Troops you hire with your own emeralds are yours, not the village's. They follow your orders and never count toward a village's strength.")));
    }

    private static Section map() {
        return new Section("The Map", List.of(GuideContent.title("Reading the world"), GuideContent.body("Recruits' world map shows every faction's territory. This mod marks each village with what it is and how strong it is."), GuideContent.gap(), GuideContent.head("The markers"), GuideContent.bullet(GuideContent.b("Crown"), " for a faction's capital, with a garrison strong enough to march."), GuideContent.bullet(GuideContent.b("Star"), " for a village that has been conquered, or is too weak to attack anybody."), GuideContent.bullet(GuideContent.b("Crossed swords"), " for one under siege right now."), GuideContent.gap(), GuideContent.head("The number"), GuideContent.body("Beneath each marker is that village's ", GuideContent.b("garrison size"), ". It is the most useful number on the map, because it is what you are about to fight."), GuideContent.gap(), GuideContent.note("Siege markers appear the instant a siege begins, wherever you are.")));
    }

    private static Section compatibility() {
        return new Section("Other Mods", List.of(GuideContent.title("What this works with"), GuideContent.body("This mod is an addon, and it plays well with several others. Everything below is detected automatically. Install it and it works; leave it out and nothing breaks."), GuideContent.gap(), GuideContent.head("Recruits, required"), GuideContent.body("By Talhanation, and the foundation this is built on. It provides the soldiers, the factions, the claims, the world map and the sieges. This mod gives those things a life of their own. Without it, nothing here runs at all."), GuideContent.gap(), GuideContent.head("Epic Knights, optional"), GuideContent.body("Armour and weapons by magistuarmory. With it installed, a soldier's kit is decided by ", GuideContent.b("what he is"), " rather than by a rung on a ladder."), GuideContent.bullet("Chainmail for archers, plate for shieldmen, jousting harness for riders."), GuideContent.bullet("A ceremonial harness for a King, with a crest and a circlet."), GuideContent.bullet("Real weapons per type: a lance, a bastard sword, a zweihander."), GuideContent.bullet("Shields in the faction's own shape, painted with its banner."), GuideContent.bullet("The mine is re-weighted towards iron, because everything here is iron."), GuideContent.note("A full company takes longer to arm this way, deliberately. An armoury becomes a long project rather than a milestone."), GuideContent.gap(), GuideContent.head("Musket Mod, optional"), GuideContent.body("By Ewewukek. Where it is installed a village's crossbowmen become ", GuideContent.b("gunners"), " instead, carrying muskets and cartridges. They cost about double and turn up about as rarely as cavalry, so a musket line is something a wealthy village fields a few of rather than an army of."), GuideContent.gap(), GuideContent.head("Corpse, optional"), GuideContent.body("By henkelmax. After a battle the ground is littered with corpses, and soldiers standing among them will help themselves to food when hungry and to gear worth having. Everything else is left for its owner to recover, and the battlefield is tidied up a few minutes after the war ends."), GuideContent.gap(), GuideContent.note("Anything a soldier picks up is re-made into his own village's kit, so scavenging never turns your army into a jumble of everyone else's colours.")));
    }

    private static Section commands() {
        return new Section("Commands", List.of(GuideContent.title("Command reference"), GuideContent.note("Operator commands are marked. Everything else any player may use."), GuideContent.gap(), GuideContent.head("Anyone"), GuideContent.bullet(GuideContent.cmd("/rvvillage"), " opens the ledger of the village you are standing in."), GuideContent.bullet(GuideContent.cmd("/rvjoin"), " joins that village's faction."), GuideContent.bullet(GuideContent.cmd("/rvhire [type] [count] [group]"), " hires troops with your own emeralds."), GuideContent.bullet(GuideContent.cmd("/rvwar <target>"), " declares war from your faction."), GuideContent.bullet(GuideContent.cmd("/rvwar accept | decline"), " answers a call to arms."), GuideContent.bullet(GuideContent.cmd("/rvwar defend"), " goes to the aid of a village under attack."), GuideContent.bullet(GuideContent.cmd("/rvgarrison"), " leaves troops holding a village you have just taken."), GuideContent.bullet(GuideContent.cmd("/rvtphome yes | no"), " answers the post-war teleport prompt."), GuideContent.bullet(GuideContent.cmd("/rvguide"), " opens this guide again."), GuideContent.gap(), GuideContent.head("Operator"), GuideContent.bullet(GuideContent.cmd("/rvfaction found <name>"), " founds a village where you stand."), GuideContent.bullet(GuideContent.cmd("/rvfaction list"), " lists every village in the world."), GuideContent.bullet(GuideContent.cmd("/rvfaction info <name>"), " prints a village's full state."), GuideContent.bullet(GuideContent.cmd("/rvfaction why <name>"), " explains why a village is not growing."), GuideContent.bullet(GuideContent.cmd("/rvfaction step [count]"), " fast-forwards the simulation."), GuideContent.bullet(GuideContent.cmd("/rvfaction materialize <name>"), " forces a village into the world."), GuideContent.bullet(GuideContent.cmd("/rvfaction dematerialize <name>"), " puts it away again."), GuideContent.bullet(GuideContent.cmd("/rvfaction war <a> <b>"), " forces a war between two villages."), GuideContent.bullet(GuideContent.cmd("/rvfaction resolve <a> <b>"), " settles one by maths immediately."), GuideContent.bullet(GuideContent.cmd("/rvfaction remove <name>"), " deletes a village."), GuideContent.bullet(GuideContent.cmd("/rvfind"), " locates the nearest village."), GuideContent.bullet(GuideContent.cmd("/rvcleanup [name]"), " clears a village, or every village, of anyone its records do not account for. For worlds carried over from an older version."), GuideContent.bullet(GuideContent.cmd("/rvrelations"), " opens the relations atlas: every faction in the world, its army, and what it makes of all the others."), GuideContent.gap(), GuideContent.note("If a village looks broken, ", GuideContent.cmd("/rvfaction why"), " is the first thing to run. It distinguishes \"saving up\", \"full\" and \"out of room\", which otherwise all look identical.")));
    }

    private GuideContent() {
    }

    public record Line(Kind kind, Component text) {
    }

    public static enum Kind {
        TITLE,
        HEADING,
        BODY,
        BULLET,
        NOTE,
        SPACER;

    }

    public record Section(String title, List<Line> lines) {
    }
}

