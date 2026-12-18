import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Should return list of all owners"
    request {
        method GET()
        url "/owners"
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body([
            [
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
            ],
            [
                id: 2,
                firstName: "Betty",
                lastName: "Davis",
                address: "638 Cardinal Ave.",
                city: "Sun Prairie",
                telephone: "6085551749",
                pets: [
                    [
                        id: 2,
                        name: "Basil",
                        birthDate: "2002-08-06T00:00:00.000Z",
                        type: [
                            id: 6,
                            name: "hamster"
                        ]
                    ]
                ]
            ]
        ])
    }
}
