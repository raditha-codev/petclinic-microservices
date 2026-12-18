import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Should return owner details by owner ID"
    request {
        method GET()
        url "/owners/1"
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body(
            id: 1,
            firstName: "George",
            lastName: "Franklin",
            address: "110 W. Liberty St.",
            city: "Madison",
            telephone: "6085551023",
            pets: [
                [
                    id: 1,
                    name: "Leo",
                    birthDate: "2000-09-07T00:00:00.000Z",
                    type: [
                        id: 1,
                        name: "cat"
                    ]
                ]
            ]
        )
    }
}
