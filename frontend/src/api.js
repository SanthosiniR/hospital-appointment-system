// The address of the Spring Boot backend
const BASE_URL = "http://localhost:8080/api";

// One small function used for every call to the backend
export async function api(path, { method = "GET", body, token } = {}) {
  const headers = { "Content-Type": "application/json" };
  if (token) {
    headers.Authorization = "Bearer " + token;
  }

  let response;
  try {
    response = await fetch(BASE_URL + path, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch (e) {
    throw new Error("Cannot reach the server. Is the backend running on port 8080?");
  }

  let data = null;
  try {
    data = await response.json();
  } catch (e) {
    // response had no JSON body
  }

  if (!response.ok) {
    const error = new Error((data && data.message) || "Something went wrong");
    error.status = response.status;
    throw error;
  }
  return data;
}
