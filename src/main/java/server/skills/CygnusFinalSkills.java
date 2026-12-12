package server.skills;
/** Unique final-book entries delegate to native GMS v83 KoC mechanics. */
public final class CygnusFinalSkills {
 private CygnusFinalSkills(){}
 public static int canonical(int id){return switch(id){
  case 11121004 -> 11111004; case 11120005 -> 11110005;
  case 12121003 -> 12111003; case 12121004 -> 12111004;
  case 13121002 -> 13111002; case 13120003 -> 13110003;
  case 14121005 -> 14111005; case 14120004 -> 14110004;
  case 15121004 -> 15111004; case 15121005 -> 15111005;
  default -> id;
 };}
}
