package takasla.model;

import static takasla.exception.Problem.allow;

public record Parties(long sender, long receiver) {
  public long partner(long me) {
    allow(me == sender || me == receiver);
    return me == sender ? receiver : sender;
  }
}
