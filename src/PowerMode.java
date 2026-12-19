package app.cookietools.cellscope;

/** Saver is an overlay. Keep the normal Live cadence while it is active. */
final class PowerMode {
 static final int ECO=2, RF_ONLY=3;
 private static final int[] MS={100,70,200,200,-1,40,20};
 static boolean saves(int choice){return choice==ECO||choice==RF_ONLY;}
 static int normal(int choice){return choice<0||choice>=MS.length||saves(choice)?0:choice;}
 static int selected(boolean saver,boolean only,int saved){
  return saver?(only?RF_ONLY:ECO):normal(saved);
 }
 static int interval(int choice){return MS[choice];}
}
