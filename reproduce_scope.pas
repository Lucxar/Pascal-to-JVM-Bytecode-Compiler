program GlobalAccess;
var g: integer;

procedure SetGlobal(val: integer);
begin
  g := val
end;

function GetGlobal: integer;
begin
  GetGlobal := g
end;

begin
  g := 10;
  writeln(g);
  SetGlobal(42);
  writeln(GetGlobal())
end.
