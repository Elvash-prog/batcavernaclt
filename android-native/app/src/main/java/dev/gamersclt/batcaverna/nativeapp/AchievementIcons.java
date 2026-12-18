package dev.gamersclt.batcaverna.nativeapp;
final class AchievementIcons {
 private static final String[] ICONS={"👣","📚","🎮","👑","🌌","🏁","🔥","🚀","💎","🏆","🥇","⏱️","⚡","🌙","🎬","🍿","✨","🎯","🕹️","🛰️","🧭","⭐","📦","🏰","🎨","🌐","🐉","🪐","🌟","✅","🦇","📖"};
 /** Ícone de traço de cada conquista do perfil (mesma ordem de AchievementTitles.NAMES). */
 private static final String[] LINES={LineIcon.GAMEPAD,LineIcon.LIST,LineIcon.LIST,LineIcon.LIST,LineIcon.LIST,LineIcon.FLAG,LineIcon.FLAG,LineIcon.FLAG,LineIcon.TROPHY,LineIcon.TROPHY,LineIcon.TROPHY,LineIcon.CLOCK,LineIcon.CLOCK,LineIcon.CLOCK,LineIcon.FILM,LineIcon.FILM,LineIcon.STAR,LineIcon.STAR,LineIcon.JOYSTICK,LineIcon.JOYSTICK,LineIcon.GRID,LineIcon.CHART,LineIcon.LIST,LineIcon.LIST,LineIcon.GRID,LineIcon.JOYSTICK,LineIcon.STAR,LineIcon.CLOCK,LineIcon.CHART,LineIcon.FLAG,LineIcon.LIST,LineIcon.FILM};
 static String line(int index){return index>=0&&index<LINES.length?LINES[index]:LineIcon.TROPHY;}
 static LineIcon drawable(int index,int color){return new LineIcon(line(index),color);}
 static String forIndex(int index){return index>=0&&index<ICONS.length?ICONS[index]:"🏅";}
}
