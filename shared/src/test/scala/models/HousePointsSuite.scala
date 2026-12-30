package models

class HousePointsSuite extends munit.FunSuite {

  test("new houses have no points") {
    assertEquals(
      HousePoints.fromRows(HousePoints.initialRows(List("Gryffondor", "Serpentard"))),
      List(HousePoints(0, "Gryffondor", 0), HousePoints(1, "Serpentard", 0))
    )
  }

  test("rows edited by hand keep their place") {
    assertEquals(
      HousePoints.fromRows(
        List(List(" Serdaigle ", " 7 "), Nil, List("", "4"), List("Poufsouffle"), List("X", "-2"))
      ),
      List(
        HousePoints(0, "Serdaigle", 7),
        HousePoints(3, "Poufsouffle", 0),
        HousePoints(4, "X", -2)
      )
    )
  }
}
