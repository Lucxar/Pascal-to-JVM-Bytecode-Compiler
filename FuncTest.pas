program FuncTest;

function Add(a, b: integer): integer;
begin
  Add := a + b
end;

function Double(x: integer): integer;
begin
  Double := x * 2
end;

begin
  writeln(Add(3, 4));
  writeln(Double(10))
end.
