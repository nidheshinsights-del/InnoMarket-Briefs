const AmazonCognitoIdentity = require("amazon-cognito-identity-js");

const poolData = {
    UserPoolId: process.env.COGNITO_USER_POOL_ID,
    ClientId: process.env.COGNITO_CLIENT_ID
};

const authenticationData = {
    Username: process.env.COGNITO_TEST_USERNAME,
    Password: process.env.COGNITO_TEST_PASSWORD
};

if (
    !poolData.UserPoolId ||
    !poolData.ClientId ||
    !authenticationData.Username
) {
    throw new Error(
        "COGNITO_USER_POOL_ID, COGNITO_CLIENT_ID and COGNITO_TEST_USERNAME are not set"
    );
}

if (!authenticationData.Password) {
    throw new Error("COGNITO_TEST_PASSWORD is not set");
}

const authenticationDetails =
    new AmazonCognitoIdentity.AuthenticationDetails(
        authenticationData
    );

const userPool =
    new AmazonCognitoIdentity.CognitoUserPool(poolData);

const cognitoUser =
    new AmazonCognitoIdentity.CognitoUser({
        Username: authenticationData.Username,
        Pool: userPool
    });

cognitoUser.authenticateUser(authenticationDetails, {
    onSuccess: function (result) {
        console.log("COGNITO JS AUTHENTICATION SUCCESS");
        console.log("Access token received:", !!result.getAccessToken());
    },

    onFailure: function (err) {
        console.error("COGNITO JS AUTHENTICATION FAILED");
        console.error("Error:", err);
    },

    newPasswordRequired: function () {
        console.error("COGNITO REQUESTED NEW PASSWORD");
    },

    mfaRequired: function () {
        console.error("COGNITO REQUESTED MFA");
    }
});