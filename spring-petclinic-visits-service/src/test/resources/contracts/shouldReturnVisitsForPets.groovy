import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Should return visits for given pet IDs"
    request {
        method GET()
        urlPath("/pets/visits") {
            queryParameters {
                parameter("petId", "1")
            }
        }
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body(
            items: [
                [
                    id: 5,
                    date: "2018-11-15",
                    description: "test visit",
                    petId: 1
                ]
            ]
        )
    }
}
