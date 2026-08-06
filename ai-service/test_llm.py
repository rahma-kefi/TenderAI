import os
from dotenv import load_dotenv
from langchain_openai import ChatOpenAI
from langchain_core.prompts import ChatPromptTemplate

load_dotenv()

llm = ChatOpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=os.getenv("OPENROUTER_API_KEY"),
    model="inclusionai/ling-3.0-flash:free",
    temperature=0,
    max_tokens=4096,
)

prompt = ChatPromptTemplate.from_messages([
    ("system", "Return a simple JSON: {\"status\": \"ok\"}")
])

print("Appel au LLM...")
response = llm.invoke(prompt.format_messages())
print("Réponse:", response.content)
