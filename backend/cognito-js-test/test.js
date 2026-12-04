const fs = require("fs");
const path = require("path");
const AmazonCognitoIdentity = require("amazon-cognito-identity-js");

const USER_POOL_ID = process.env.COGNITO_USER_POOL_ID;
const CLIENT_ID = process.env.COGNITO_CLIENT_ID;
const USERNAME = process.env.COGNITO_TEST_USERNAME;

const password = process.env.COGNITO_TEST_PASSWORD;

if (!USER_POOL_ID || !CLIENT_ID || !USERNAME) {
    console.error(
        "COGNITO_USER_POOL_ID, COGNITO_CLIENT_ID and COGNITO_TEST_USERNAME environment variables must be set"
    );
    process.exit(1);
}

if (!password) {
    console.error(
        "COGNITO_TEST_PASSWORD environment variable is not set"
    );
    process.exit(1);
}

const authenticationData = {
    Username: USERNAME,
    Password: password
};

const authenticationDetails =
    new AmazonCognitoIdentity.AuthenticationDetails(
        authenticationData
    );

const userPool =
    new AmazonCognitoIdentity.CognitoUserPool({
        UserPoolId: USER_POOL_ID,
        ClientId: CLIENT_ID
    });

const cognitoUser =
    new AmazonCognitoIdentity.CognitoUser({
        Username: USERNAME,
        Pool: userPool
    });

cognitoUser.authenticateUser(authenticationDetails, {

    onSuccess: function (result) {

        const accessToken =
            result.getAccessToken();

        if (!accessToken) {
            console.error(
                "COGNITO AUTHENTICATION FAILED: access token missing"
            );
            process.exit(1);
        }

        const tokenValue =
            accessToken.getJwtToken();

        const tokenFile =
            path.join(__dirname, ".access-token");

        fs.writeFileSync(
            tokenFile,
            tokenValue,
            {
                encoding: "utf8",
                mode: 0o600
            }
        );

        console.log(
            "COGNITO JS AUTHENTICATION SUCCESS"
        );

        console.log(
            "Access token received: true"
        );

        console.log(
            "Access token written to local test file"
        );

        process.exit(0);
    },

    onFailure: function (err) {

        console.error(
            "COGNITO JS AUTHENTICATION FAILED"
        );

        console.error(
            "Error:",
            err
        );

        process.exit(1);
    },

    newPasswordRequired: function () {

        console.error(
            "COGNITO REQUESTED NEW PASSWORD"
        );

        process.exit(1);
    },

    mfaRequired: function () {

        console.error(
            "COGNITO REQUESTED MFA"
        );

        process.exit(1);
    }

});